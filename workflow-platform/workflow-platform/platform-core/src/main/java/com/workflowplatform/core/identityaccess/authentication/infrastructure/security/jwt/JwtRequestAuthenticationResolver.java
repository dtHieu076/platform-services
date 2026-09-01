package com.workflowplatform.core.identityaccess.authentication.infrastructure.security.jwt;

import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAccountRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationAuthorizationPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationClockPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.AuthenticationTokenParserPort;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RevokedTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationAccountView;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;

import java.util.Locale;
import java.util.Optional;

/**
 * Class chịu trách nhiệm giải mã, kiểm tra tính hợp lệ của JWT Token 
 * và trích xuất thông tin người dùng (ActorPrincipal).
 */
public final class JwtRequestAuthenticationResolver {

    private static final String ACTIVE_STATUS = "active";

    private final AuthenticationTokenParserPort tokenParser;
    private final RevokedTokenRepositoryPort revokedTokens;
    private final AuthenticationAccountRepositoryPort accounts;
    private final AuthenticationAuthorizationPort authorization;
    private final AuthenticationClockPort clock;

    public JwtRequestAuthenticationResolver(
            AuthenticationTokenParserPort tokenParser,
            RevokedTokenRepositoryPort revokedTokens,
            AuthenticationAccountRepositoryPort accounts,
            AuthenticationAuthorizationPort authorization,
            AuthenticationClockPort clock
    ) {
        this.tokenParser = tokenParser;
        this.revokedTokens = revokedTokens;
        this.accounts = accounts;
        this.authorization = authorization;
        this.clock = clock;
    }

    /*
     * Xác thực chuỗi JWT thô và chuyển đổi thành đối tượng ActorPrincipal.
     */
    public Optional<ActorPrincipal> resolve(String rawToken) {
        
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }

        String normalizedToken = rawToken.trim();

        return tokenParser.parse(normalizedToken)
                // Điều kiện 1: Token phải chứa userId và chưa hết hạn so với thời gian hiện tại
                .filter(parsed -> parsed.userId() != null
                        && parsed.expiresAt() != null
                        && parsed.expiresAt().isAfter(clock.now())
                )
                // Điều kiện 2: Hash của token không nằm trong danh sách các token đã bị thu hồi (Blacklist/Revoked)
                .filter(parsed -> !revokedTokens.isRevoked(
                        tokenParser.hash(normalizedToken)
                ))
                // Bắt đầu truy vấn CSDL để tìm tài khoản tương ứng với userId
                .flatMap(parsed -> accounts.findById(parsed.userId()))
                // Điều kiện 3: Tài khoản phải ở trạng thái đang hoạt động (Active)
                .filter(this::isActive)
                // Đóng gói thông tin tài khoản, quyền hạn (Roles) và nhóm (Teams) thành đối tượng ActorPrincipal
                .map(account -> ActorPrincipal.user(
                        account.id(),
                        account.email(),
                        authorization.rolesOf(account.id()),
                        authorization.teamIdsOf(account.id())
                ));
    }

    /*
     * Kiểm tra tài khoản có đang ở trạng thái hợp lệ và active hay không.
     */
    private boolean isActive(AuthenticationAccountView account) {
        if (account == null || account.id() == null) {
            return false;
        }

        if (account.deletedAt() != null) {
            return false;
        }

        // Kiểm tra chuỗi trạng thái có bằng "active" (loại bỏ khoảng trắng và không phân biệt chữ hoa/thường)
        return account.status() != null
                && ACTIVE_STATUS.equals(
                        account.status()
                               .trim()
                               .toLowerCase(Locale.ROOT)
                );
    }
}