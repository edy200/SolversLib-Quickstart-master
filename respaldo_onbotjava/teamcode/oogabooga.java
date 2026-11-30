package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.internal.android.dx.cf.attrib.AttEnclosingMethod;

@TeleOp(name = "testy", group = "Robot")
public class oogabooga extends OpMode {

    // da variables
    private ElapsedTime runtime = new ElapsedTime();
    private DcMotor leftMotor = null;
    private DcMotor rightMotor = null;
    private DcMotor leftArmMotor = null;
    private DcMotor rightArmMotor = null;
    private CRServo frontServo = null;
    private CRServo backServo = null;
    static final double COUNTS_PER_MOTOR_REV = 288;
    static final double GEAR_REDUCTION = 2.7778;
    static final double COUNTS_PER_GEAR_REV = COUNTS_PER_MOTOR_REV * GEAR_REDUCTION;
    static final double COUNTS_PER_DEGREE = COUNTS_PER_GEAR_REV/360;

    // when init button is pressed on the RC
    public void init() {
        // da hardwaremap
        telemetry.addData("Status", "Initializing");
        leftMotor = hardwareMap.get(DcMotor.class, "leftMotor");
        rightMotor = hardwareMap.get(DcMotor.class, "rightMotor");
        leftArmMotor = hardwareMap.get(DcMotor.class, "leftArmMotor");
        rightArmMotor = hardwareMap.get(DcMotor.class, "rightArmMotor");
        frontServo = hardwareMap.get(CRServo.class, "frontServo");
        backServo = hardwareMap.get(CRServo.class, "backServo");

        // right motor needs to be reverse in order to go forward
        leftMotor.setDirection(DcMotor.Direction.REVERSE);
        rightMotor.setDirection(DcMotor.Direction.FORWARD);
        telemetry.addData("Status", "Initialized");
        telemetry.addData("Position", leftMotor.getCurrentPosition());
    }

    public void loop() {
        
        telemetry.addData("Position",
                leftMotor.getCurrentPosition());

        leftMotor.setPower(gamepad1.left_stick_y);
        rightMotor.setPower(gamepad1.right_stick_y);

        if (gamepad1.dpad_up) {
            // up
            leftArmMotor.setPower(0.75);
            rightArmMotor.setPower(-0.75);
        } else if (gamepad1.dpad_down) {
            // down
            leftArmMotor.setPower(-0.75);
            rightArmMotor.setPower(0.75);
        } else {
            // 0 motion
            leftArmMotor.setPower(0);
            rightArmMotor.setPower(0);
        }
        if (gamepad1.right_bumper) {
            frontServo.setPower(1.0);
            backServo.setPower(1.0);
        }

        telemetry.addData("Arm Test", // for getting encoder value for degrees n stuff
                String.valueOf(leftArmMotor.getCurrentPosition()),
                rightArmMotor.getCurrentPosition());
        telemetry.addData("Starting at",  "%7d :%7d",
                leftMotor.getCurrentPosition(),
                rightMotor.getCurrentPosition());
        telemetry.addData("Front Servo Power", frontServo.getPower());
        telemetry.addData("Back Servo Power", backServo.getPower());
        telemetry.update();
    }
}

