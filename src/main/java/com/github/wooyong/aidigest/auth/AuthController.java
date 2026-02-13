package com.github.wooyong.aidigest.auth;

import com.github.wooyong.aidigest.common.ApiErrorResponse;
import com.github.wooyong.aidigest.user.UserAccount;
import com.github.wooyong.aidigest.user.UserAccountService;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "회원가입/로그인/세션 인증 관련 API")
public class AuthController {

    private final UserAccountService userAccountService;
    private final AuthenticationManager authenticationManager;

    /**
     * 이메일/비밀번호로 신규 계정을 생성한다.
     */
    @PostMapping("/signup")
    @Operation(summary = "회원가입", description = "email + password 기반 계정을 생성한다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "회원가입 성공",
                    content = @Content(schema = @Schema(implementation = AuthUserResponse.class))),
            @ApiResponse(responseCode = "400", description = "요청값 검증 실패 또는 이메일 중복",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {"timestamp":"2026-02-13T17:20:00+09:00","status":400,"error":"Bad Request","message":"Email already exists","path":"/api/v1/auth/signup"}
                                    """)))
    })
    public ResponseEntity<AuthUserResponse> signup(@Valid @RequestBody SignupRequest request) {
        UserAccount user = userAccountService.signup(request.email(), request.password());
        return ResponseEntity.ok(new AuthUserResponse(user.getId(), user.getEmail()));
    }

    /**
     * 사용자 인증 후 세션을 생성하고 SecurityContext를 세션에 저장한다.
     */
    @PostMapping("/login")
    @Operation(summary = "로그인", description = "인증 성공 시 세션(JSESSIONID)을 발급한다.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "로그인 성공",
                    content = @Content(schema = @Schema(implementation = AuthUserResponse.class))),
            @ApiResponse(responseCode = "401", description = "인증 실패",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class),
                            examples = @ExampleObject(value = """
                                    {"timestamp":"2026-02-13T17:20:00+09:00","status":401,"error":"Unauthorized","message":"Invalid email or password","path":"/api/v1/auth/login"}
                                    """)))
    })
    public ResponseEntity<AuthUserResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password()));

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        HttpSession session = httpRequest.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

        UserAccount user = userAccountService.getByEmail(authentication.getName());
        return ResponseEntity.ok(new AuthUserResponse(user.getId(), user.getEmail()));
    }

    /**
     * 현재 세션을 무효화하고 인증 컨텍스트를 제거한다.
     */
    @PostMapping("/logout")
    @Operation(summary = "로그아웃", description = "현재 로그인 세션을 종료한다.")
    @SecurityRequirement(name = "sessionAuth")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "로그아웃 성공"),
            @ApiResponse(responseCode = "401", description = "인증 없음",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok().build();
    }

    /**
     * 현재 인증된 사용자 정보를 조회한다.
     */
    @GetMapping("/me")
    @Operation(summary = "내 정보 조회", description = "세션 기반 인증 사용자의 식별 정보를 반환한다.")
    @SecurityRequirement(name = "sessionAuth")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "조회 성공",
                    content = @Content(schema = @Schema(implementation = AuthUserResponse.class))),
            @ApiResponse(responseCode = "401", description = "인증 없음",
                    content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<AuthUserResponse> me(@AuthenticationPrincipal org.springframework.security.core.userdetails.User principal) {
        UserAccount user = userAccountService.getByEmail(principal.getUsername());
        return ResponseEntity.ok(new AuthUserResponse(user.getId(), user.getEmail()));
    }
}
