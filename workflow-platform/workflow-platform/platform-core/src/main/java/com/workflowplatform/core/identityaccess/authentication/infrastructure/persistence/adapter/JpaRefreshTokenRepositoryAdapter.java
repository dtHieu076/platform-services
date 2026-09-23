package com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.adapter;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.RefreshTokenRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.domain.model.RefreshTokenSession;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.mapper.RefreshTokenSessionJpaMapper;
import com.workflowplatform.core.identityaccess.authentication.infrastructure.persistence.repository.RefreshTokenSessionSpringDataRepository;
import java.time.Instant; import java.util.Optional; import java.util.UUID;
public final class JpaRefreshTokenRepositoryAdapter implements RefreshTokenRepositoryPort {
 private final RefreshTokenSessionSpringDataRepository repo; private final RefreshTokenSessionJpaMapper mapper;
 public JpaRefreshTokenRepositoryAdapter(RefreshTokenSessionSpringDataRepository r,RefreshTokenSessionJpaMapper m){repo=r;mapper=m;}
 public RefreshTokenSession save(RefreshTokenSession s){return mapper.toDomain(repo.save(mapper.toEntity(s)));}
 public Optional<RefreshTokenSession> findByHashForUpdate(String h){return repo.findByTokenHashForUpdate(h).map(mapper::toDomain);}
 public void revokeFamily(UUID f,Instant at,String reason){repo.revokeFamily(f,at,reason);}
 public void revokeAllByUserId(UUID u,Instant at,String reason){repo.revokeAllByUserId(u,at,reason);}
 public int deleteExpired(Instant now){return repo.deleteExpired(now);}
}
