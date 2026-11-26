package com.pedidos360.bff.controller;

import com.pedidos360.bff.client.KafkaAdminClient;
import com.pedidos360.bff.dto.TopicAdminRequestDTO;
import com.pedidos360.bff.dto.TopicConfigUpdateRequestDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Proxy del BFF hacia ms-pedidos360-kafka-admin.
 * Protegido mediante JWT de Microsoft Entra ID y restringido al rol ADMIN (ver SecurityConfig).
 */
@Validated
@RestController
@RequestMapping("/api/kafka-admin")
public class KafkaAdminProxyController {

    private final KafkaAdminClient kafkaAdminClient;

    public KafkaAdminProxyController(KafkaAdminClient kafkaAdminClient) {
        this.kafkaAdminClient = kafkaAdminClient;
    }

    @GetMapping("/topics")
    public ResponseEntity<List<Map<String, Object>>> listTopics(
            @RequestParam(name = "includeInternal", defaultValue = "false") boolean includeInternal) {
        return kafkaAdminClient.listTopics(includeInternal);
    }

    @GetMapping("/topics/{name}")
    public ResponseEntity<Map<String, Object>> describeTopic(@PathVariable("name") @NotBlank String name) {
        return kafkaAdminClient.describeTopic(name);
    }

    @PostMapping("/topics")
    public ResponseEntity<Map<String, Object>> createTopic(@Valid @RequestBody TopicAdminRequestDTO request) {
        return kafkaAdminClient.createTopic(request);
    }

    @RequestMapping(value = "/topics/{name}/config", method = {RequestMethod.PATCH, RequestMethod.PUT})
    public ResponseEntity<Map<String, Object>> updateTopicConfig(
            @PathVariable("name") @NotBlank String name,
            @Valid @RequestBody TopicConfigUpdateRequestDTO request) {
        return kafkaAdminClient.updateTopicConfig(name, request);
    }

    @DeleteMapping("/topics/{name}")
    public ResponseEntity<Map<String, String>> deleteTopic(@PathVariable("name") @NotBlank String name) {
        return kafkaAdminClient.deleteTopic(name);
    }

    @GetMapping("/consumer-groups")
    public ResponseEntity<List<Map<String, Object>>> listConsumerGroups() {
        return kafkaAdminClient.listConsumerGroups();
    }

    @GetMapping("/consumer-groups/{groupId}")
    public ResponseEntity<Map<String, Object>> inspectConsumerGroup(
            @PathVariable("groupId") @NotBlank String groupId) {
        return kafkaAdminClient.inspectConsumerGroup(groupId);
    }
}
