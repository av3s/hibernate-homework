package sorokin.java.course;

import me.paulschwarz.springdotenv.spring.DotenvApplicationInitializer;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import sorokin.java.course.console.OperationsConsoleListener;

public class Main {
    public static void main(String[] args) {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            new DotenvApplicationInitializer().initialize(context);
            context.scan("sorokin.java.course");
            context.refresh();
            OperationsConsoleListener consoleListener = context.getBean(OperationsConsoleListener.class);
            consoleListener.runBank();
        }
    }
}
