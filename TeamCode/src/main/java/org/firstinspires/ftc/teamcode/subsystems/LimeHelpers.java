package org.firstinspires.ftc.teamcode.subsystems;

import org.firstinspires.ftc.teamcode.calculos.PoseMath;

import static org.firstinspires.ftc.teamcode.utilidades.TurretConstants.CAM_FWD;
import static org.firstinspires.ftc.teamcode.utilidades.TurretConstants.CAM_LEFT;
import static org.firstinspires.ftc.teamcode.utilidades.TurretConstants.MAX_POSE_JUMP_IN;
import static org.firstinspires.ftc.teamcode.utilidades.TurretConstants.MAX_TURRET_ERR_DEG;
import static org.firstinspires.ftc.teamcode.utilidades.TurretConstants.PIVOT_FWD;
import static org.firstinspires.ftc.teamcode.utilidades.TurretConstants.PIVOT_LEFT;

import com.pedropathing.math.Pose;
import com.qualcomm.hardware.limelightvision.LLResult;
import com.qualcomm.hardware.limelightvision.LLResultTypes;
import com.qualcomm.hardware.limelightvision.Limelight3A;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.seattlesolvers.solverslib.command.SubsystemBase;
import com.seattlesolvers.solverslib.geometry.Pose2d;

import org.firstinspires.ftc.robotcore.external.navigation.Pose3D;

import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

public class LimeHelpers extends SubsystemBase {

    Limelight3A lime;
    private final Supplier<Pose> robotPose;        // follower::pose
    private final DoubleSupplier turretAngle;      // turret::getAngle (rad)
    private LLResult last;

    public LimeHelpers(HardwareMap hard,Supplier<Pose> robotPose, DoubleSupplier turretAngle){
     lime = hard.get(Limelight3A.class, "lime");

     lime.pipelineSwitch(0);
     lime.start();
     this.robotPose = robotPose;
     this.turretAngle = turretAngle;


    }
    public Pose3D poseFake(){
        return lime.getLatestResult().getBotpose();
    }

    public void PoseEstimation(double turrentAngle){
       double x = poseFake().getPosition().x;
       double y = poseFake().getPosition().y;
       double z = poseFake().getPosition().z;


    }


    @Override
    public void periodic() {
        Pose r = robotPose.get();
        double camHeading = PoseMath.headingPedroToFtc(r.heading() + turretAngle.getAsDouble());
        lime.updateRobotOrientation(Math.toDegrees(camHeading));
        last = lime.getLatestResult();
    }

    public Double getAimTx(int[] tags) {
        if (last == null || !last.isValid()) return null;
        double sum = 0;
        int n = 0;
        for (LLResultTypes.FiducialResult t : last.getFiducialResults()) {
            for (int id : tags) {
                if (t.getFiducialId() == id) {
                    sum += t.getTargetXDegrees();
                    n++;
                    break;
                }
            }
        }
        return n > 0 ? sum / n : null;
    }
    public double[] getPoseEstimate(double turretErrDeg, double speedIn, double angVelRad) {
        if (last == null || !last.isValid()) return null;
        if (turretErrDeg > MAX_TURRET_ERR_DEG || speedIn > 20 || Math.abs(angVelRad) > 1.0) return null;
        if (last.getBotposeTagCount() == 0) return null;

        Pose3D mt2 = last.getBotpose_MT2();
        if (mt2 == null) return null;
        double mx = mt2.getPosition().x, my = mt2.getPosition().y;
        if (mx == 0 && my == 0) return null; // lectura inválida

        Pose r = robotPose.get();
        double[] cam = PoseMath.ftcToPedro(mx, my);
        double[] est = PoseMath.robotFromCamera(
                cam[0], cam[1], r.heading(), turretAngle.getAsDouble(),
                PIVOT_FWD, PIVOT_LEFT, CAM_FWD, CAM_LEFT);

        // descarta saltos grandes respecto a la odometría
            if (Math.hypot(est[0] - r.x(), est[1] - r.y()) > MAX_POSE_JUMP_IN) return null;
        return est;
    }
    public boolean hasTarget() {
        return last != null && last.isValid();
    }


}
