package az.iktex.organization.structure.testders;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class TestdersApplication {

	public static void main(String[] args) {
		SpringApplication.run(TestdersApplication.class, args);
	}

}
