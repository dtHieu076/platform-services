package com.workflowplatform.core.identityaccess.authentication.application.usecase;

import com.workflowplatform.core.identityaccess.authentication.application.port.in.GetRevokedTokenStatusUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.*;
import com.workflowplatform.core.identityaccess.authentication.application.query.GetRevokedTokenStatusQuery;
import com.workflowplatform.core.identityaccess.authentication.application.view.RevokedTokenStatusView;

public final class GetRevokedTokenStatusHandler implements GetRevokedTokenStatusUseCase { private final AuthenticationTokenParserPort parser; private final RevokedTokenRepositoryPort repo; public GetRevokedTokenStatusHandler(AuthenticationTokenParserPort parser, RevokedTokenRepositoryPort repo) { this.parser=parser; this.repo=repo; } public RevokedTokenStatusView execute(GetRevokedTokenStatusQuery query) { return new RevokedTokenStatusView(repo.isRevoked(parser.hash(query.token()))); } }
