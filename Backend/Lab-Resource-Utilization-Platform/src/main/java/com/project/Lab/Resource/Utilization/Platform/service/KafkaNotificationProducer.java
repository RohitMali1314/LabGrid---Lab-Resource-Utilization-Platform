package com.project.Lab.Resource.Utilization.Platform.service;
import com.project.Lab.Resource.Utilization.Platform.dto.NotificationEvent;
import com.project.Lab.Resource.Utilization.Platform.security.KafkaConfig;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaNotificationProducer {
    private final ObjectProvider<KafkaTemplate<String, NotificationEvent>> templates;
    private final NotificationService notifications;
    private final boolean kafkaEnabled;
    public KafkaNotificationProducer(ObjectProvider<KafkaTemplate<String, NotificationEvent>> templates,
            NotificationService notifications, @Value("${labgrid.kafka.enabled:false}") boolean kafkaEnabled) {
        this.templates = templates; this.notifications = notifications; this.kafkaEnabled = kafkaEnabled;
    }
    public void publish(NotificationEvent event) {
        if (kafkaEnabled) {
            templates.getObject().send(KafkaConfig.NOTIFICATION_TOPIC, String.valueOf(event.getUserId()), event);
        } else {
            notifications.processKafkaNotification(event);
        }
    }
}
