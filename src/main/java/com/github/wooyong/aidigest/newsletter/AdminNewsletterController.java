package com.github.wooyong.aidigest.newsletter;

import com.github.wooyong.aidigest.common.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/newsletters")
@RequiredArgsConstructor
@Tag(name = "Admin Newsletter", description = "뉴스레터 배치 수동 트리거 API")
@SecurityRequirement(name = "sessionAuth")
public class AdminNewsletterController {

    private final NewsletterDispatchService newsletterDispatchService;

    @PostMapping("/trigger")
    @Operation(summary = "뉴스레터 생성 요청 수동 트리거", description = "해당 날짜 기준으로 구독 종목별 Kafka 생성 이벤트를 발행한다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "트리거 성공",
                    content = @Content(schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "400", description = "날짜 포맷 오류",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "인증 없음",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<String> trigger(
            @Parameter(description = "대상 날짜(yyyy-MM-dd), 미입력 시 서버 오늘 날짜", example = "2026-02-13")
            @RequestParam(required = false) @Pattern(regexp = "\\d{4}-\\d{2}-\\d{2}") String date
    ) {
        LocalDate targetDate = date == null ? LocalDate.now() : LocalDate.parse(date);
        int count = newsletterDispatchService.publishGenerateRequests(targetDate);
        return ResponseEntity.ok("Published generate requests for " + count + " symbols");
    }
}
