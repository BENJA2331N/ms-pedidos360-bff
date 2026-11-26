package com.pedidos360.bff.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pedidos360.bff.client.KafkaAdminClient;
import com.pedidos360.bff.config.RoleConverter;
import com.pedidos360.bff.config.SecurityConfig;
import com.pedidos360.bff.dto.TopicAdminRequestDTO;
import com.pedidos360.bff.dto.TopicConfigUpdateRequestDTO;
import com.pedidos360.bff.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(KafkaAdminProxyController.class)
@Import({SecurityConfig.class, RoleConverter.class, GlobalExceptionHandler.class})
class KafkaAdminProxyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private JwtDecoder jwtDecoder;

    @MockBean
    private KafkaAdminClient kafkaAdminClient;

    @Test
    @DisplayName("Sin JWT retorna 401 Unauthorized en /api/kafka-admin/topics")
    void unauthenticatedReturns401() throws Exception {
        mockMvc.perform(get("/api/kafka-admin/topics"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("OPERADOR o CLIENTE recibe 403 Forbidden en /api/kafka-admin/topics")
    void nonAdminReturns403() throws Exception {
        mockMvc.perform(get("/api/kafka-admin/topics")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_OPERADOR"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("ADMIN puede crear tópico válido POST /api/kafka-admin/topics -> 201 Created")
    void adminCanCreateTopic() throws Exception {
        TopicAdminRequestDTO dto = new TopicAdminRequestDTO();
        dto.setName("pedidos360.ordenes.eventos");
        dto.setPartitions(3);
        dto.setCleanupPolicy("delete");

        when(kafkaAdminClient.createTopic(any()))
                .thenReturn(ResponseEntity.status(HttpStatus.CREATED)
                        .body(Map.of("mensaje", "Tópico creado correctamente", "topico", "pedidos360.ordenes.eventos")));

        mockMvc.perform(post("/api/kafka-admin/topics")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.topico").value("pedidos360.ordenes.eventos"));
    }

    @Test
    @DisplayName("ADMIN con nombre de tópico inválido recibe 400 Bad Request sin invocar downstream")
    void invalidTopicReturns400() throws Exception {
        TopicAdminRequestDTO invalid = new TopicAdminRequestDTO();
        invalid.setName("");

        mockMvc.perform(post("/api/kafka-admin/topics")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(kafkaAdminClient);
    }

    @Test
    @DisplayName("ADMIN puede actualizar configuración e inspeccionar consumer groups")
    void adminCanUpdateTopicAndInspectGroups() throws Exception {
        TopicConfigUpdateRequestDTO update = new TopicConfigUpdateRequestDTO();
        update.setRetentionMs(259200000L);

        when(kafkaAdminClient.updateTopicConfig(eq("pedidos360.inventario.eventos"), any()))
                .thenReturn(ResponseEntity.ok(Map.of("mensaje", "ok")));
        when(kafkaAdminClient.listConsumerGroups())
                .thenReturn(ResponseEntity.ok(List.of(Map.of("groupId", "pedidos360-ordenes-analitica-group"))));

        mockMvc.perform(patch("/api/kafka-admin/topics/pedidos360.inventario.eventos/config")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/kafka-admin/consumer-groups")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].groupId").value("pedidos360-ordenes-analitica-group"));
    }
}
