package org.firstinspires.ftc.teamcode.subsystems;

import com.bylazar.configurables.annotations.Configurable;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.seattlesolvers.solverslib.command.Command;
import com.seattlesolvers.solverslib.command.Commands;
import com.seattlesolvers.solverslib.command.SubsystemBase;
import com.seattlesolvers.solverslib.hardware.motors.Motor;
import com.seattlesolvers.solverslib.hardware.motors.MotorEx;
import com.seattlesolvers.solverslib.hardware.servos.ServoEx;

@Configurable
public class Spindexer extends SubsystemBase {

    MotorEx m1;
    ServoEx S1;

    // Posiciones del servo (0 a 1). Se cambian en vivo desde Panels.
    public static double SERVO_HOME = 0.339;
    public static double SERVO_UP = 0.53;

    // Velocidades del motor del spindexer
    public static double VEL_INTAKE = 0.10;
    public static double VEL_DISPARO = 0.25;
    public static double VEL_MANUAL = 0.15;  // gatillo izquierdo: mueve solo el spindexer
    public static double VEL_REVERSA = -0.15; // comando Reversa: gira al revés para sacar o destrabar piezas

    // MODO PRUEBA: con MODO_PRUEBA_SERVO = true, cada vez que CAMBIAS angleTest el servo va ahí.
    // Mueve angleTest hasta la posición que quieras y cópiala a SERVO_HOME o SERVO_UP.
    // Solo actúa cuando cambia el valor, así que no bloquea Up()/HomeServo() de las rutinas.
    public static boolean MODO_PRUEBA_SERVO = false;
    public static double angleTest = 0;
    private double ultimoAngleTest = Double.NaN;


    public Spindexer(HardwareMap hard){

    m1 = new MotorEx(hard, "spin");
    S1 = new ServoEx(hard, "spinS");

    m1.setInverted(true);
    m1.setZeroPowerBehavior(Motor.ZeroPowerBehavior.BRAKE);
    S1.setInverted(true);


    }

    /** Última posición mandada al servo del spindexer (0 a 1). */
    public double getServoPos(){
        return S1.get();
    }

    /** Mueve el servo un poco desde donde está (para calibrar con el control). */
    public void moverServo(double delta){
        double actual = S1.get();
        if (Double.isNaN(actual)) actual = SERVO_HOME;
        S1.set(Math.max(0, Math.min(1, actual + delta)));
    }

    /** Potencia que el código le está mandando al motor del spindexer (para diagnosticar en Panels). */
    public double getPotencia(){
        return m1.get();
    }

    /** Pone el motor del spindexer a una potencia cualquiera (-1 a 1). */
    public void setVelocidad(double potencia){
        m1.set(potencia);
    }

    public void HomeServo(){
      S1.set(SERVO_HOME);
    }

    public void Stop(){
        m1.set(0);
    }

    public void IntakeSpeed(){
        m1.set(VEL_INTAKE);
    }

    public void ShootSpeed(){
        m1.set(VEL_DISPARO);
    }

    /** Gira solo el motor del spindexer (sin servo). */
    public void ManualSpeed(){
        m1.set(VEL_MANUAL);
    }

    /** Gira el spindexer al revés (comando Reversa). */
    public void Reversa(){
        m1.set(VEL_REVERSA);
    }

    public void Up(){

        S1.set(SERVO_UP);
    }

    public void Globalupdate(){
        S1.set(angleTest);
    }

    @Override
    public void periodic() {
        if (MODO_PRUEBA_SERVO && angleTest != ultimoAngleTest) {
            S1.set(angleTest);
            ultimoAngleTest = angleTest;
        } else if (!MODO_PRUEBA_SERVO) {
            ultimoAngleTest = Double.NaN; // al volver a prenderlo, aplica angleTest una vez
        }
    }

    public Command SpindexerCommands(int nomber){

        switch ( nomber){
            case 1:
                return Commands.runOnce(()-> HomeServo());

            case 2:
                return  Commands.runOnce(()-> Stop());

            case 3:
                return Commands.runOnce(()-> IntakeSpeed());

            case 4:
                return Commands.runOnce(()-> ShootSpeed());
            case 5:
                return Commands.runOnce(()-> Up());

            case 6:
                return Commands.runOnce(()-> Globalupdate());

            default:
                return null;

        }

    }



}
