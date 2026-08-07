package com.expensesplitter;

import com.expensesplitter.dto.BalanceResponse;
import com.expensesplitter.dto.CreateExpenseRequest;
import com.expensesplitter.dto.CreateGroupRequest;
import com.expensesplitter.dto.CreateMemberRequest;
import com.expensesplitter.dto.MemberResponse;
import com.expensesplitter.dto.SettlementResponse;
import com.expensesplitter.dto.SplitShareRequest;
import com.expensesplitter.model.SplitType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ExpenseSplitterIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void endToEndBangkokTripScenario() throws Exception {
        Long groupId = createGroup("Bangkok Trip", "Friends vacation");
        MemberResponse alice = addMember(groupId, "Alice");
        MemberResponse bob = addMember(groupId, "Bob");
        MemberResponse charlie = addMember(groupId, "Charlie");

        addCustomExpense(groupId, alice.getId(), bob.getId(), "40.00", "Alice paid Bob");
        addCustomExpense(groupId, bob.getId(), charlie.getId(), "40.00", "Bob paid Charlie");
        addCustomExpense(groupId, charlie.getId(), alice.getId(), "10.00", "Charlie paid Alice");

        MvcResult balanceResult = mockMvc.perform(get("/api/groups/{groupId}/balances", groupId))
                .andExpect(status().isOk())
                .andReturn();

        List<BalanceResponse> balances = objectMapper.readValue(
                balanceResult.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, BalanceResponse.class));

        assertThat(findBalance(balances, "Alice")).isEqualByComparingTo("30.00");
        assertThat(findBalance(balances, "Bob")).isEqualByComparingTo("0.00");
        assertThat(findBalance(balances, "Charlie")).isEqualByComparingTo("-30.00");

        MvcResult settlementResult = mockMvc.perform(get("/api/groups/{groupId}/settlements", groupId))
                .andExpect(status().isOk())
                .andReturn();

        List<SettlementResponse> settlements = objectMapper.readValue(
                settlementResult.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, SettlementResponse.class));

        assertThat(settlements).hasSize(1);
        assertThat(settlements.get(0).getFromMemberName()).isEqualTo("Charlie");
        assertThat(settlements.get(0).getToMemberName()).isEqualTo("Alice");
        assertThat(settlements.get(0).getAmount()).isEqualByComparingTo("30.00");
    }

    @Test
    void equalSplitExpense_shouldDistributeCostAmongAllMembers() throws Exception {
        Long groupId = createGroup("Dinner", null);
        MemberResponse alice = addMember(groupId, "Alice");
        addMember(groupId, "Bob");
        addMember(groupId, "Charlie");

        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("Museum tickets");
        request.setAmount(new BigDecimal("120.00"));
        request.setPayerId(alice.getId());
        request.setSplitType(SplitType.EQUAL_ALL);

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.splits.length()").value(3));

        mockMvc.perform(get("/api/groups/{groupId}/balances", groupId))
                .andExpect(status().isOk());

        MvcResult balanceResult = mockMvc.perform(get("/api/groups/{groupId}/balances", groupId))
                .andReturn();

        List<BalanceResponse> balances = objectMapper.readValue(
                balanceResult.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, BalanceResponse.class));

        assertThat(findBalance(balances, "Alice")).isEqualByComparingTo("80.00");
        assertThat(findBalance(balances, "Bob")).isEqualByComparingTo("-40.00");
        assertThat(findBalance(balances, "Charlie")).isEqualByComparingTo("-40.00");
    }

    @Test
    void createGroup_withInvalidPayload_shouldReturnBadRequest() throws Exception {
        CreateGroupRequest request = new CreateGroupRequest();
        request.setName("");

        mockMvc.perform(post("/api/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getGroup_whenNotFound_shouldReturn404() throws Exception {
        mockMvc.perform(get("/api/groups/{groupId}", 9999L))
                .andExpect(status().isNotFound());
    }

    private Long createGroup(String name, String description) throws Exception {
        CreateGroupRequest request = new CreateGroupRequest();
        request.setName(name);
        request.setDescription(description);

        MvcResult result = mockMvc.perform(post("/api/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        return response.get("id").asLong();
    }

    private MemberResponse addMember(Long groupId, String name) throws Exception {
        CreateMemberRequest request = new CreateMemberRequest();
        request.setName(name);

        MvcResult result = mockMvc.perform(post("/api/groups/{groupId}/members", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readValue(result.getResponse().getContentAsString(), MemberResponse.class);
    }

    private void addCustomExpense(Long groupId, Long payerId, Long beneficiaryId,
                                  String amount, String description) throws Exception {
        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription(description);
        request.setAmount(new BigDecimal(amount));
        request.setPayerId(payerId);
        request.setSplitType(SplitType.CUSTOM);

        SplitShareRequest split = new SplitShareRequest();
        split.setMemberId(beneficiaryId);
        split.setShareAmount(new BigDecimal(amount));
        request.setSplits(List.of(split));

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    private BigDecimal findBalance(List<BalanceResponse> balances, String memberName) {
        return balances.stream()
                .filter(balance -> balance.getMemberName().equals(memberName))
                .findFirst()
                .orElseThrow()
                .getNetBalance();
    }
}
