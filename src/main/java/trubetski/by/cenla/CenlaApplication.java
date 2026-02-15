package trubetski.by.cenla;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import trubetski.by.cenla.env.EnvLoader;

@SpringBootApplication
@Profile("dev")
@EnableScheduling
public class CenlaApplication {

	public static void main(String[] args) {
		EnvLoader.loadEnv();
		SpringApplication.run(CenlaApplication.class, args);
	}
}
