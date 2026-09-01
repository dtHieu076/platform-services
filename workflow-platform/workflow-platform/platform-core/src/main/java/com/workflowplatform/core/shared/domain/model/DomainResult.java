package com.workflowplatform.core.shared.domain.model;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.workflowplatform.core.shared.domain.event.DomainEvent;

/**
 * Ket qua cua mot hanh vi nghiep vu tren aggregate BAT BIEN: gom trang thai moi
 * ({@code state}) va cac {@link DomainEvent} vua sinh ra. Application keo
 * {@code events()} de day vao Outbox/EventPublisher trong cung giao dich.
 *
 * <p>Vi aggregate bat bien (copy-on-write), event KHONG the "nho" bang cach
 * mutate object. Thay vao do, event duoc TRA RA nhu mot gia tri di kem state
 * moi -> khong bao gio bi mat.</p>
 *
 * @param <A> kieu aggregate
 */
public record DomainResult<A>(A state, List<DomainEvent> events) {

    public DomainResult {
        events = (events == null) ? List.of() : List.copyOf(events);
    }

    /** Ket qua khong sinh event. */
    public static <A> DomainResult<A> of(A state) {
        return new DomainResult<>(state, List.of());
    }

    /** Ket qua kem cac event (theo thu tu truyen vao). */
    public static <A> DomainResult<A> of(A state, DomainEvent... events) {
        return new DomainResult<>(state, List.of(events));
    }

    /** Doi kieu state, GIU nguyen event. */
    public <B> DomainResult<B> map(Function<? super A, ? extends B> f) {
        return new DomainResult<>(f.apply(state), events);
    }

    /**
     * Noi tiep mot hanh vi khac tren state hien tai, GOP event theo dung thu tu
     * (event buoc truoc + event buoc sau). Vi du:
     * <pre>job.start(t1).andThen(j -&gt; j.complete(res, n, t2))</pre>
     */
    public <B> DomainResult<B> andThen(Function<? super A, DomainResult<B>> f) {
        DomainResult<B> next = f.apply(state);
        List<DomainEvent> merged = new ArrayList<>(this.events);
        merged.addAll(next.events);
        return new DomainResult<>(next.state, merged);
    }
}
