package com.expensesplitter.controller;

import com.expensesplitter.dto.CreateMemberRequest;
import com.expensesplitter.dto.MemberResponse;
import com.expensesplitter.exception.GlobalExceptionHandler;
import com.expensesplitter.exception.ResourceNotFoundException;
import com.expensesplitter.service.MemberService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MemberController.class)
@Import(GlobalExceptionHandler.class)
class MemberControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private MemberService memberService;

    @Test
    void addMember_valid_returns201() throws Exception {
        CreateMemberRequest request = new CreateMemberRequest();
        request.setName("Alice");

        when(memberService.addMember(eq(1L), org.mockito.ArgumentMatchers.any(CreateMemberRequest.class)))
                .thenReturn(new MemberResponse(10L, "Alice"));

        mockMvc.perform(post("/api/groups/1/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Alice"));
    }

    @Test
    void addMember_blankName_returns400() throws Exception {
        CreateMemberRequest request = new CreateMemberRequest();
        request.setName("");

        mockMvc.perform(post("/api/groups/1/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addMember_groupNotFound_returns404() throws Exception {
        CreateMemberRequest request = new CreateMemberRequest();
        request.setName("Alice");

        when(memberService.addMember(eq(999L), org.mockito.ArgumentMatchers.any(CreateMemberRequest.class)))
                .thenThrow(new ResourceNotFoundException("Group not found"));

        mockMvc.perform(post("/api/groups/999/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getMembers_returns200WithList() throws Exception {
        when(memberService.getMembers(1L)).thenReturn(List.of(new MemberResponse(1L, "Alice")));

        mockMvc.perform(get("/api/groups/1/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Alice"));
    }

    @Test
    void getMembers_groupNotFound_returns404() throws Exception {
        when(memberService.getMembers(999L))
                .thenThrow(new ResourceNotFoundException("Group not found"));

        mockMvc.perform(get("/api/groups/999/members"))
                .andExpect(status().isNotFound());
    }
}
