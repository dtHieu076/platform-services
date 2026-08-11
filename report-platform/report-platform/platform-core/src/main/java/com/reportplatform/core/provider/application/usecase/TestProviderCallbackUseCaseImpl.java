package com.reportplatform.core.provider.application.usecase;

import com.reportplatform.core.provider.application.command.TestProviderCallbackCommand;
import com.reportplatform.core.provider.application.port.in.TestProviderCallbackUseCase;
import com.reportplatform.core.provider.application.port.out.CallbackProbePort;
import com.reportplatform.core.provider.application.port.out.ProviderReadModel;
import com.reportplatform.core.provider.application.view.CallbackTestResultView;
import com.reportplatform.core.provider.application.view.ProviderView;
import com.reportplatform.core.provider.domain.exception.ProviderNotFoundException;
import com.reportplatform.core.provider.domain.model.ProviderId;

import java.util.Objects;

/**
 * US-12. Read-only + network I/O → KHÔNG transactional.
 *  S1 reachable → OK.
 *  S2 timeout/không phản hồi → reachable=false + cảnh báo (KHÔNG đổi provider).
 *  S3 URL không https → httpsWarning=true (khuyến nghị https ở production).
 */
public final class TestProviderCallbackUseCaseImpl implements TestProviderCallbackUseCase {

    private final ProviderReadModel readModel;
    private final CallbackProbePort probe;

    public TestProviderCallbackUseCaseImpl(ProviderReadModel readModel, CallbackProbePort probe) {
        this.readModel = Objects.requireNonNull(readModel, "readModel");
        this.probe = Objects.requireNonNull(probe, "probe");
    }

    @Override
    public CallbackTestResultView execute(TestProviderCallbackCommand cmd) {
        Objects.requireNonNull(cmd, "command");
        ProviderId id = ProviderId.of(cmd.providerId());
        ProviderView p = readModel.findDetail(id)
                .orElseThrow(() -> new ProviderNotFoundException(id));

        String url = p.callbackUrl();
        if (url == null || url.isBlank()) {
            return new CallbackTestResultView(null, false, null, null, false,
                    "Provider chưa cấu hình callback URL.");
        }

        boolean httpsWarning = !url.toLowerCase().startsWith("https://");
        CallbackProbePort.ProbeResult r = probe.probe(url);

        String message;
        if (r.reachable()) {
            message = "Callback phản hồi HTTP " + r.statusCode()
                    + " trong " + r.responseTimeMs() + "ms."
                    + (httpsWarning ? " CẢNH BÁO: nên dùng https ở production." : "");
        } else {
            message = "Callback URL không phản hồi"
                    + (r.error() != null ? (": " + r.error()) : "")
                    + ". Vẫn có thể lưu Provider (có thể chưa deploy)."
                    + (httpsWarning ? " CẢNH BÁO: nên dùng https ở production." : "");
        }

        return new CallbackTestResultView(url, r.reachable(), r.statusCode(),
                r.responseTimeMs(), httpsWarning, message);
    }
}
