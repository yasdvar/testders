package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Hidden;
import az.iktex.organization.structure.testders.service.EnrollmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@Hidden
@RestController
@RequestMapping("/api/tx-demo")
public class TxDemoController {
    private final EnrollmentService enrollmentService;

    @PostMapping("/reserve-seat/{courseId}")
    public String reserveSeat(@PathVariable Long courseId){
        enrollmentService.reserveSeat(courseId);
        return "Seat reserved successfully";
    }

}
