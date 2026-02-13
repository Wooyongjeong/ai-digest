package com.github.wooyong.aidigest.subscription;

import com.github.wooyong.aidigest.common.ApiErrorResponse;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/subscriptions")
@RequiredArgsConstructor
@Tag(name = "Subscription", description = "주식 종목 구독 관리 API")
@SecurityRequirement(name = "sessionAuth")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @GetMapping
    @Operation(summary = "내 구독 목록 조회", description = "현재 로그인한 사용자의 구독 종목 목록을 조회한다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "조회 성공",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = SubscriptionItemResponse.class)))),
            @ApiResponse(responseCode = "401", description = "인증 없음",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<List<SubscriptionItemResponse>> list(@AuthenticationPrincipal User principal) {
        return ResponseEntity.ok(subscriptionService.listMySubscriptions(principal.getUsername()));
    }

    @PostMapping
    @Operation(summary = "종목 구독", description = "현재 로그인한 사용자가 특정 종목을 구독한다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "구독 성공",
                    content = @Content(schema = @Schema(implementation = SubscriptionItemResponse.class))),
            @ApiResponse(responseCode = "400", description = "이미 구독했거나 요청값 오류",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {"timestamp":"2026-02-13T17:20:00+09:00","status":400,"error":"Bad Request","message":"Already subscribed to AAPL","path":"/api/v1/subscriptions"}
                                    """))),
            @ApiResponse(responseCode = "401", description = "인증 없음",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<SubscriptionItemResponse> subscribe(
            @AuthenticationPrincipal User principal,
            @Valid @RequestBody SubscribeRequest request
    ) {
        return ResponseEntity.ok(subscriptionService.subscribe(principal.getUsername(), request));
    }

    @DeleteMapping("/{symbol}")
    @Operation(summary = "종목 구독 해지", description = "심볼 기준으로 구독을 해지한다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "구독 해지 성공"),
            @ApiResponse(responseCode = "400", description = "구독 정보 없음",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "인증 없음",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> unsubscribe(
            @AuthenticationPrincipal User principal,
            @Parameter(description = "해지할 종목 심볼", example = "AAPL")
            @PathVariable String symbol
    ) {
        subscriptionService.unsubscribe(principal.getUsername(), symbol);
        return ResponseEntity.noContent().build();
    }
}
