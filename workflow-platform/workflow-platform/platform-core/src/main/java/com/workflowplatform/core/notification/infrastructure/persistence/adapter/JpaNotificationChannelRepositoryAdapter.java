package com.workflowplatform.core.notification.infrastructure.persistence.adapter;

import com.workflowplatform.core.notification.application.mapper.NotificationChannelViewMapper;
import com.workflowplatform.core.notification.application.port.out.NotificationChannelRepositoryPort;
import com.workflowplatform.core.notification.application.query.ListNotificationChannelsQuery;
import com.workflowplatform.core.notification.application.view.NotificationChannelPageView;
import com.workflowplatform.core.notification.domain.model.NotificationChannel;
import com.workflowplatform.core.notification.infrastructure.persistence.mapper.NotificationChannelJpaMapper;
import com.workflowplatform.core.notification.infrastructure.persistence.repository.NotificationChannelSpringDataRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;

public final class JpaNotificationChannelRepositoryAdapter implements NotificationChannelRepositoryPort {
    private final NotificationChannelSpringDataRepository repository; private final NotificationChannelJpaMapper mapper; private final NotificationChannelViewMapper viewMapper;
    public JpaNotificationChannelRepositoryAdapter(NotificationChannelSpringDataRepository repository, NotificationChannelJpaMapper mapper, NotificationChannelViewMapper viewMapper) { this.repository=repository; this.mapper=mapper; this.viewMapper=viewMapper; }
    public NotificationChannel save(NotificationChannel channel) { return mapper.toDomain(repository.save(mapper.toEntity(channel))); }
    public Optional<NotificationChannel> findById(UUID id) { return repository.findById(id).map(mapper::toDomain); }
    public void delete(UUID id) { repository.deleteById(id); }
    public NotificationChannelPageView list(ListNotificationChannelsQuery query) { var p=repository.findAll(PageRequest.of(Math.max(0, query.page()-1), Math.max(1, query.pageSize()))); return new NotificationChannelPageView(p.stream().map(mapper::toDomain).map(viewMapper::toView).toList(), p.getTotalElements(), query.page(), query.pageSize()); }
}
