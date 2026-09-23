package com.workflowplatform.core.identityaccess.authentication.infrastructure.security.jwt;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.*;
import com.workflowplatform.core.identityaccess.authentication.application.view.*;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.config.AuthenticationSessionProperties;
import com.workflowplatform.core.platform.security.authentication.jwt.JwtService;
import java.time.*; import java.util.*;
public final class JwtAuthenticationTokenIssuerAdapter implements AuthenticationTokenIssuerPort {
 private final JwtService jwt; private final AuthenticationClockPort clock; private final AuthenticationSessionProperties properties;
 public JwtAuthenticationTokenIssuerAdapter(JwtService j,AuthenticationClockPort c,AuthenticationSessionProperties p){jwt=j;clock=c;properties=p;}
 public String issue(UUID u,String e,Set<String> r,Set<UUID> t){return issueAccess(u,e,r,t,UUID.randomUUID()).token();}
 public TokenRefreshView issueRefresh(UUID u,String e,Set<String> r,Set<UUID> t){var a=issueAccess(u,e,r,t,UUID.randomUUID());return new TokenRefreshView(a.token(),a.expiresAt());}
 public AccessTokenView issueAccess(UUID u,String e,Set<String> r,Set<UUID> t,UUID family){Map<String,Object> c=new HashMap<>();c.put("email",e);c.put("roles",r==null?List.of():r.stream().sorted().toList());c.put("teamIds",t==null?List.of():t.stream().map(UUID::toString).sorted().toList());c.put("jti",UUID.randomUUID().toString());c.put("sid",family.toString());String token=jwt.issueToken(u.toString(),c,properties.accessTokenTtl());return new AccessTokenView(token,clock.now().plus(properties.accessTokenTtl()));}
}
