package br.com.forjaflow;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

import static org.mockito.Mockito.mockStatic;

class ForjaflowApplicationTest {
    @Test
    void delegatesStartupToSpringApplication() {
        String[] args = {"--spring.main.web-application-type=none"};

        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            ForjaflowApplication.main(args);

            springApplication.verify(() -> SpringApplication.run(ForjaflowApplication.class, args));
        }
    }
}
