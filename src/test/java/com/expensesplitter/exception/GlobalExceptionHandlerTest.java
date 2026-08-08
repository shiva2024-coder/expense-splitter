package com.expensesplitter.exception;

import com.expensesplitter.controller.GroupController;
import com.expensesplitter.dto.CreateGroupRequest;
import com.expensesplitter.service.GroupService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GroupController.class)
@Import(GlobalExceptionHandler.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private GroupService groupService;

    @Test
    void handleResourceNotFoundException_returns404WithStandardShape() throws Exception {
        when(groupService.getGroup(999L))
                .thenThrow(new ResourceNotFoundException("Group not found with id: 999"));

        mockMvc.perform(get("/api/groups/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Group not found with id: 999"))
                .andExpect(jsonPath("$.path").value("/api/groups/999"));
    }

    @Test
    void handleBusinessValidationException_returns400WithStandardShape() throws Exception {
        when(groupService.createGroup(any(CreateGroupRequest.class)))
                .thenThrow(new BusinessValidationException("Invalid business rule"));

        CreateGroupRequest request = new CreateGroupRequest();
        request.setName("Valid");

        mockMvc.perform(post("/api/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid business rule"));
    }

    @Test
    void handleValidationException_returns400WithFieldErrors() throws Exception {
        CreateGroupRequest request = new CreateGroupRequest();
        request.setName("");

        mockMvc.perform(post("/api/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message", containsString("name")));
    }

    @Test
    void handleGenericException_returns500() throws Exception {
        when(groupService.getGroup(1L)).thenThrow(new RuntimeException("Unexpected"));

        mockMvc.perform(get("/api/groups/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }
}
