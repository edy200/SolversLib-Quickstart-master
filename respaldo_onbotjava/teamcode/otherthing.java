package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.util.ElapsedTime;

@TeleOp(name = "joystick movement", group = "Robot")
public class otherthing extends OpMode {

    // da variables
    private ElapsedTime runtime = new ElapsedTime();
    private DcMotor leftMotor = null;
    private DcMotor rightMotor = null;
    private DcMotor leftArmMotor = null;
    private DcMotor rightArmMotor = null;
    static final double COUNTS_PER_MOTOR_REV = 288;
    static final double GEAR_REDUCTION = 2.7778;
    static final double COUNTS_PER_GEAR_REV = COUNTS_PER_MOTOR_REV * GEAR_REDUCTION;
    static final double COUNTS_PER_DEGREE = COUNTS_PER_GEAR_REV/360;

    // when init button is pressed on the RC
    @Override
    public void init() {
        // da hardwaremap
        telemetry.addData("Status", "Initializing");
        leftMotor = hardwareMap.get(DcMotor.class, "leftMotor");
        rightMotor = hardwareMap.get(DcMotor.class, "rightMotor");
        leftArmMotor = hardwareMap.get(DcMotor.class, "leftArmMotor");
        rightArmMotor = hardwareMap.get(DcMotor.class, "rightArmMotor");

        // right motor needs to be reverse in order to go forward
        leftMotor.setDirection(DcMotorSimple.Direction.FORWARD);
        rightMotor.setDirection(DcMotorSimple.Direction.REVERSE);
        telemetry.addData("Status", "Initialized");
    }

    @Override
    public void loop() {

        double forwardpower = gamepad1.right_trigger;
        double reversepower = -gamepad1.left_trigger;

        leftMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        rightMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        
        leftMotor.setPower(gamepad1.left_stick_y);
        rightMotor.setPower(gamepad1.right_stick_y);
        
        if (gamepad1.dpad_up) {
            // up
            leftArmMotor.setPower(0.5);
            rightArmMotor.setPower(-0.5);
        } else if (gamepad1.dpad_down) {
            // down
            leftArmMotor.setPower(-0.5);
            rightArmMotor.setPower(0.5);
        } else {
            // 0 motion
            leftArmMotor.setPower(0);
            rightArmMotor.setPower(0);
        }
        telemetry.addData("Arm Test",
                String.valueOf(leftArmMotor.getCurrentPosition()),
                rightMotor.getCurrentPosition());
        telemetry.addData("Starting at",  "%7d :%7d",
                leftMotor.getCurrentPosition(),
                rightMotor.getCurrentPosition());
        telemetry.update();
    }

}
