package trubetski.by.cenla;


import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import trubetski.by.cenla.env.EnvLoader;

@SpringBootApplication
public class TestApplication {
    public static void main(String[] args) {
        EnvLoader.loadEnv();
        SpringApplication.run(TestApplication.class, args);
    }
}
