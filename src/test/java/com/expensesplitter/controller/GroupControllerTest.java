package com.expensesplitter.controller;

import com.expensesplitter.dto.CreateGroupRequest;
import com.expensesplitter.dto.GroupResponse;
import com.expensesplitter.exception.GlobalExceptionHandler;
import com.expensesplitter.exception.ResourceNotFoundException;
import com.expensesplitter.service.GroupService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(GroupController.class)
@Import(GlobalExceptionHandler.class)
class GroupControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private GroupService groupService;

    @Test
    void createGroup_validRequest_returns201() throws Exception {
        CreateGroupRequest request = new CreateGroupRequest();
        request.setName("Trip");
        request.setDescription("Vacation");

        GroupResponse response = new GroupResponse();
        response.setId(1L);
        response.setName("Trip");
        response.setDescription("Vacation");
        response.setCreatedAt(Instant.now());

        when(groupService.createGroup(any(CreateGroupRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Trip"));
    }

    @Test
    void createGroup_blankName_returns400() throws Exception {
        CreateGroupRequest request = new CreateGroupRequest();
        request.setName("");

        mockMvc.perform(post("/api/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createGroup_nameTooLong_returns400() throws Exception {
        CreateGroupRequest request = new CreateGroupRequest();
        request.setName("a".repeat(101));

        mockMvc.perform(post("/api/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAllGroups_returns200WithList() throws Exception {
        GroupResponse response = new GroupResponse();
        response.setId(1L);
        response.setName("Trip");

        when(groupService.getAllGroups()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Trip"));
    }

    @Test
    void getGroup_found_returns200() throws Exception {
        GroupResponse response = new GroupResponse();
        response.setId(1L);
        response.setName("Trip");

        when(groupService.getGroup(1L)).thenReturn(response);

        mockMvc.perform(get("/api/groups/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Trip"));
    }

    @Test
    void getGroup_notFound_returns404() throws Exception {
        when(groupService.getGroup(999L))
                .thenThrow(new ResourceNotFoundException("Group not found with id: 999"));

        mockMvc.perform(get("/api/groups/999"))
                .andExpect(status().isNotFound());
    }
}
