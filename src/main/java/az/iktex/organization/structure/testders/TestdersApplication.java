package az.iktex.organization.structure.testders;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TestdersApplication {

	public static void main(String[] args) {
		SpringApplication.run(TestdersApplication.class, args);
	}

}
