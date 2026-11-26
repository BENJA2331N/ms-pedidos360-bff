package com.pedidos360.bff.client;

import com.pedidos360.bff.dto.TopicAdminRequestDTO;
import com.pedidos360.bff.dto.TopicConfigUpdateRequestDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Cliente HTTP del BFF hacia ms-pedidos360-kafka-admin (puerto 8084).
 * Usa {@link RestClient} con {@link JdkClientHttpRequestFactory} para soportar GET, POST, PATCH y DELETE.
 */
@Component
public class KafkaAdminClient {

    private final RestClient restClient;

    public KafkaAdminClient(@Value("${clients.kafka-admin-url:http://localhost:8084}") String kafkaAdminUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(kafkaAdminUrl)
                .requestFactory(new JdkClientHttpRequestFactory())
                .build();
    }

    public ResponseEntity<List<Map<String, Object>>> listTopics(boolean includeInternal) {
        return restClient.get()
                .uri("/api/kafka-admin/topics?includeInternal={inc}", includeInternal)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<>() {});
    }

    public ResponseEntity<Map<String, Object>> describeTopic(String name) {
        return restClient.get()
                .uri("/api/kafka-admin/topics/{name}", name)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<>() {});
    }

    public ResponseEntity<Map<String, Object>> createTopic(TopicAdminRequestDTO dto) {
        return restClient.post()
                .uri("/api/kafka-admin/topics")
                .contentType(MediaType.APPLICATION_JSON)
                .body(dto)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<>() {});
    }

    public ResponseEntity<Map<String, Object>> updateTopicConfig(String name, TopicConfigUpdateRequestDTO dto) {
        return restClient.patch()
                .uri("/api/kafka-admin/topics/{name}/config", name)
                .contentType(MediaType.APPLICATION_JSON)
                .body(dto)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<>() {});
    }

    public ResponseEntity<Map<String, String>> deleteTopic(String name) {
        return restClient.delete()
                .uri("/api/kafka-admin/topics/{name}", name)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<>() {});
    }

    public ResponseEntity<List<Map<String, Object>>> listConsumerGroups() {
        return restClient.get()
                .uri("/api/kafka-admin/consumer-groups")
                .retrieve()
                .toEntity(new ParameterizedTypeReference<>() {});
    }

    public ResponseEntity<Map<String, Object>> inspectConsumerGroup(String groupId) {
        return restClient.get()
                .uri("/api/kafka-admin/consumer-groups/{groupId}", groupId)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<>() {});
    }
}
