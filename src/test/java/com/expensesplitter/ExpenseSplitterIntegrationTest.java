package com.expensesplitter;

import com.expensesplitter.currency.TestExchangeRateConfig;
import com.expensesplitter.dto.BalanceResponse;
import com.expensesplitter.dto.CreateExpenseRequest;
import com.expensesplitter.dto.CreateGroupRequest;
import com.expensesplitter.dto.CreateMemberRequest;
import com.expensesplitter.dto.ExpenseResponse;
import com.expensesplitter.dto.GroupResponse;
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
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestExchangeRateConfig.class)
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

        List<BalanceResponse> balances = getBalances(groupId);

        assertThat(findBalance(balances, "Alice")).isEqualByComparingTo("30.00");
        assertThat(findBalance(balances, "Bob")).isEqualByComparingTo("0.00");
        assertThat(findBalance(balances, "Charlie")).isEqualByComparingTo("-30.00");

        List<SettlementResponse> settlements = getSettlements(groupId);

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
        request.setCurrency("INR");

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.splits.length()").value(3));

        List<BalanceResponse> balances = getBalances(groupId);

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

    @Test
    void createGroup_withDescriptionNull_shouldSucceed() throws Exception {
        CreateGroupRequest request = new CreateGroupRequest();
        request.setName("No Description Group");

        mockMvc.perform(post("/api/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("No Description Group"));
    }

    @Test
    void getAllGroups_shouldReturnCreatedGroups() throws Exception {
        createGroup("Group A", null);
        createGroup("Group B", null);

        MvcResult result = mockMvc.perform(get("/api/groups"))
                .andExpect(status().isOk())
                .andReturn();

        List<GroupResponse> groups = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, GroupResponse.class));

        assertThat(groups).hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void getGroup_shouldReturnMemberAndExpenseCounts() throws Exception {
        Long groupId = createGroup("Counts Group", null);
        addMember(groupId, "Alice");

        mockMvc.perform(get("/api/groups/{groupId}", groupId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberCount").value(1))
                .andExpect(jsonPath("$.expenseCount").value(0));
    }

    @Test
    void addMember_toNonExistentGroup_returns404() throws Exception {
        CreateMemberRequest request = new CreateMemberRequest();
        request.setName("Alice");

        mockMvc.perform(post("/api/groups/{groupId}/members", 9999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void addMember_blankName_returns400() throws Exception {
        Long groupId = createGroup("Members", null);
        CreateMemberRequest request = new CreateMemberRequest();
        request.setName("");

        mockMvc.perform(post("/api/groups/{groupId}/members", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMembers_forValidGroup_returnsAllMembers() throws Exception {
        Long groupId = createGroup("Team", null);
        addMember(groupId, "Alice");
        addMember(groupId, "Bob");
        addMember(groupId, "Charlie");

        MvcResult result = mockMvc.perform(get("/api/groups/{groupId}/members", groupId))
                .andExpect(status().isOk())
                .andReturn();

        List<MemberResponse> members = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, MemberResponse.class));

        assertThat(members).hasSize(3);
    }

    @Test
    void getMembers_forNonExistentGroup_returns404() throws Exception {
        mockMvc.perform(get("/api/groups/{groupId}/members", 9999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void createExpense_EQUAL_SELECTED_subset() throws Exception {
        Long groupId = createGroup("Dinner", null);
        MemberResponse alice = addMember(groupId, "Alice");
        MemberResponse bob = addMember(groupId, "Bob");
        addMember(groupId, "Charlie");

        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("Selected split");
        request.setAmount(new BigDecimal("100.00"));
        request.setPayerId(alice.getId());
        request.setSplitType(SplitType.EQUAL_SELECTED);
        request.setCurrency("INR");

        SplitShareRequest share1 = new SplitShareRequest();
        share1.setMemberId(alice.getId());
        SplitShareRequest share2 = new SplitShareRequest();
        share2.setMemberId(bob.getId());
        request.setSplits(List.of(share1, share2));

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.splits.length()").value(2));
    }

    @Test
    void createExpense_CUSTOM_valid() throws Exception {
        Long groupId = createGroup("Custom", null);
        MemberResponse alice = addMember(groupId, "Alice");
        MemberResponse bob = addMember(groupId, "Bob");

        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("Custom split");
        request.setAmount(new BigDecimal("75.00"));
        request.setPayerId(alice.getId());
        request.setSplitType(SplitType.CUSTOM);
        request.setCurrency("INR");

        SplitShareRequest share1 = new SplitShareRequest();
        share1.setMemberId(alice.getId());
        share1.setShareAmount(new BigDecimal("25.00"));
        SplitShareRequest share2 = new SplitShareRequest();
        share2.setMemberId(bob.getId());
        share2.setShareAmount(new BigDecimal("50.00"));
        request.setSplits(List.of(share1, share2));

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.splits.length()").value(2));
    }

    @Test
    void createExpense_CUSTOM_sumMismatch_returns400() throws Exception {
        Long groupId = createGroup("Mismatch", null);
        MemberResponse alice = addMember(groupId, "Alice");
        MemberResponse bob = addMember(groupId, "Bob");

        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("Bad sum");
        request.setAmount(new BigDecimal("100.00"));
        request.setPayerId(alice.getId());
        request.setSplitType(SplitType.CUSTOM);
        request.setCurrency("INR");

        SplitShareRequest share1 = new SplitShareRequest();
        share1.setMemberId(alice.getId());
        share1.setShareAmount(new BigDecimal("40.00"));
        SplitShareRequest share2 = new SplitShareRequest();
        share2.setMemberId(bob.getId());
        share2.setShareAmount(new BigDecimal("40.00"));
        request.setSplits(List.of(share1, share2));

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createExpense_onEmptyGroup_returns404() throws Exception {
        Long groupId = createGroup("Empty", null);

        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("No members");
        request.setAmount(new BigDecimal("10.00"));
        request.setPayerId(1L);
        request.setSplitType(SplitType.EQUAL_ALL);
        request.setCurrency("INR");

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void createExpense_payerNotInGroup_returns404() throws Exception {
        Long groupId = createGroup("Payer test", null);
        addMember(groupId, "Alice");

        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("Bad payer");
        request.setAmount(new BigDecimal("10.00"));
        request.setPayerId(9999L);
        request.setSplitType(SplitType.EQUAL_ALL);
        request.setCurrency("INR");

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void createExpense_EQUAL_SELECTED_duplicateMember_returns400() throws Exception {
        Long groupId = createGroup("Duplicate", null);
        MemberResponse alice = addMember(groupId, "Alice");

        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("Duplicate");
        request.setAmount(new BigDecimal("10.00"));
        request.setPayerId(alice.getId());
        request.setSplitType(SplitType.EQUAL_SELECTED);
        request.setCurrency("INR");

        SplitShareRequest share = new SplitShareRequest();
        share.setMemberId(alice.getId());
        request.setSplits(List.of(share, share));

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getExpenses_returnsAllForGroup() throws Exception {
        Long groupId = createGroup("Expenses", null);
        MemberResponse alice = addMember(groupId, "Alice");
        MemberResponse bob = addMember(groupId, "Bob");

        addCustomExpense(groupId, alice.getId(), bob.getId(), "10.00", "One");
        addCustomExpense(groupId, bob.getId(), alice.getId(), "20.00", "Two");

        MvcResult result = mockMvc.perform(get("/api/groups/{groupId}/expenses", groupId))
                .andExpect(status().isOk())
                .andReturn();

        List<ExpenseResponse> expenses = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, ExpenseResponse.class));

        assertThat(expenses).hasSize(2);
    }

    @Test
    void getExpense_byId_returnsDetails() throws Exception {
        Long groupId = createGroup("Single expense", null);
        MemberResponse alice = addMember(groupId, "Alice");
        MemberResponse bob = addMember(groupId, "Bob");

        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("Detail test");
        request.setAmount(new BigDecimal("50.00"));
        request.setPayerId(alice.getId());
        request.setSplitType(SplitType.CUSTOM);
        request.setCurrency("INR");
        SplitShareRequest split = new SplitShareRequest();
        split.setMemberId(bob.getId());
        split.setShareAmount(new BigDecimal("50.00"));
        request.setSplits(List.of(split));

        MvcResult createResult = mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        ExpenseResponse created = objectMapper.readValue(
                createResult.getResponse().getContentAsString(), ExpenseResponse.class);

        mockMvc.perform(get("/api/groups/{groupId}/expenses/{expenseId}", groupId, created.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Detail test"))
                .andExpect(jsonPath("$.splits.length()").value(1));
    }

    @Test
    void getExpense_wrongGroup_returns404() throws Exception {
        Long groupA = createGroup("A", null);
        Long groupB = createGroup("B", null);
        MemberResponse alice = addMember(groupA, "Alice");
        MemberResponse bob = addMember(groupA, "Bob");

        addCustomExpense(groupA, alice.getId(), bob.getId(), "10.00", "Expense");

        MvcResult result = mockMvc.perform(get("/api/groups/{groupId}/expenses", groupA))
                .andReturn();
        List<ExpenseResponse> expenses = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, ExpenseResponse.class));

        mockMvc.perform(get("/api/groups/{groupId}/expenses/{expenseId}", groupB, expenses.get(0).getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void createExpense_unevenEqualSplit_remainderToFirst() throws Exception {
        Long groupId = createGroup("Uneven", null);
        MemberResponse alice = addMember(groupId, "Alice");
        addMember(groupId, "Bob");
        addMember(groupId, "Charlie");

        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("Uneven");
        request.setAmount(new BigDecimal("100.00"));
        request.setPayerId(alice.getId());
        request.setSplitType(SplitType.EQUAL_ALL);
        request.setCurrency("INR");

        MvcResult result = mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        ExpenseResponse expense = objectMapper.readValue(
                result.getResponse().getContentAsString(), ExpenseResponse.class);

        assertThat(expense.getSplits().get(0).getShareAmount()).isEqualByComparingTo("33.34");
    }

    @Test
    void balances_emptyGroup_allZero() throws Exception {
        Long groupId = createGroup("Zero balances", null);
        addMember(groupId, "Alice");
        addMember(groupId, "Bob");

        List<BalanceResponse> balances = getBalances(groupId);

        assertThat(findBalance(balances, "Alice")).isEqualByComparingTo("0.00");
        assertThat(findBalance(balances, "Bob")).isEqualByComparingTo("0.00");
    }

    @Test
    void balances_nonExistentGroup_returns404() throws Exception {
        mockMvc.perform(get("/api/groups/{groupId}/balances", 9999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void settlements_nonExistentGroup_returns404() throws Exception {
        mockMvc.perform(get("/api/groups/{groupId}/settlements", 9999L))
                .andExpect(status().isNotFound());
    }

    @Test
    void settlements_allSettled_returnsEmpty() throws Exception {
        Long groupId = createGroup("Settled", null);
        MemberResponse alice = addMember(groupId, "Alice");
        MemberResponse bob = addMember(groupId, "Bob");

        addCustomExpense(groupId, alice.getId(), bob.getId(), "50.00", "Alice pays");
        addCustomExpense(groupId, bob.getId(), alice.getId(), "50.00", "Bob pays");

        List<SettlementResponse> settlements = getSettlements(groupId);

        assertThat(settlements).isEmpty();
    }

    @Test
    void memberFromGroupA_cannotBePayerInGroupB() throws Exception {
        Long groupA = createGroup("A", null);
        Long groupB = createGroup("B", null);
        MemberResponse alice = addMember(groupA, "Alice");
        addMember(groupB, "Bob");

        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("Cross group");
        request.setAmount(new BigDecimal("10.00"));
        request.setPayerId(alice.getId());
        request.setSplitType(SplitType.EQUAL_ALL);
        request.setCurrency("INR");

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void errorResponse_hasStandardShape() throws Exception {
        mockMvc.perform(get("/api/groups/{groupId}", 9999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message", containsString("Group not found")))
                .andExpect(jsonPath("$.path").value("/api/groups/9999"));
    }

    @Test
    void multiCurrencyExpenses_shouldSettleInRequestedCurrency() throws Exception {
        CreateGroupRequest groupRequest = new CreateGroupRequest();
        groupRequest.setName("Asia Trip");

        MvcResult groupResult = mockMvc.perform(post("/api/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(groupRequest)))
                .andExpect(status().isCreated())
                .andReturn();
        Long groupId = objectMapper.readTree(groupResult.getResponse().getContentAsString()).get("id").asLong();

        MemberResponse alice = addMember(groupId, "Alice");
        MemberResponse bob = addMember(groupId, "Bob");

        addCustomExpenseInCurrency(groupId, alice.getId(), bob.getId(), "100.00", "USD", "Alice paid Bob in USD");
        addCustomExpenseInCurrency(groupId, bob.getId(), alice.getId(), "3000.00", "THB", "Bob paid Alice in THB");

        MvcResult balanceResult = mockMvc.perform(get("/api/groups/{groupId}/balances", groupId)
                        .param("currency", "INR"))
                .andExpect(status().isOk())
                .andReturn();

        List<BalanceResponse> balances = objectMapper.readValue(
                balanceResult.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, BalanceResponse.class));

        assertThat(balances.get(0).getCurrency()).isEqualTo("INR");
        assertThat(balances.get(0).getBalancesByCurrency()).isNotEmpty();

        MvcResult settlementResult = mockMvc.perform(get("/api/groups/{groupId}/settlements", groupId)
                        .param("currency", "THB"))
                .andExpect(status().isOk())
                .andReturn();

        List<SettlementResponse> settlements = objectMapper.readValue(
                settlementResult.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, SettlementResponse.class));

        assertThat(settlements).isNotEmpty();
        assertThat(settlements.get(0).getCurrency()).isEqualTo("THB");
    }

    @Test
    void createGroup_withoutDefaultCurrency_shouldDefaultToInr() throws Exception {
        CreateGroupRequest request = new CreateGroupRequest();
        request.setName("Default Currency Group");

        mockMvc.perform(post("/api/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.defaultCurrency").value("INR"));
    }

    @Test
    void createGroup_withDefaultCurrency_shouldNormalizeCode() throws Exception {
        CreateGroupRequest request = new CreateGroupRequest();
        request.setName("Thailand Trip");
        request.setDefaultCurrency("thb");

        mockMvc.perform(post("/api/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.defaultCurrency").value("THB"));
    }

    @Test
    void createExpense_missingCurrency_returns400() throws Exception {
        Long groupId = createGroup("Currency Validation", null);
        MemberResponse alice = addMember(groupId, "Alice");
        addMember(groupId, "Bob");

        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("No currency");
        request.setAmount(new BigDecimal("10.00"));
        request.setPayerId(alice.getId());
        request.setSplitType(SplitType.EQUAL_ALL);

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createExpense_invalidCurrency_returns400() throws Exception {
        Long groupId = createGroup("Invalid Currency", null);
        MemberResponse alice = addMember(groupId, "Alice");
        addMember(groupId, "Bob");

        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("Bad currency");
        request.setAmount(new BigDecimal("10.00"));
        request.setPayerId(alice.getId());
        request.setSplitType(SplitType.EQUAL_ALL);
        request.setCurrency("ZZZ");

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Invalid currency code")));
    }

    @Test
    void createExpense_lowercaseCurrency_shouldBeNormalized() throws Exception {
        Long groupId = createGroup("Lowercase Currency", null);
        MemberResponse alice = addMember(groupId, "Alice");
        addMember(groupId, "Bob");

        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription("Lowercase");
        request.setAmount(new BigDecimal("60.00"));
        request.setPayerId(alice.getId());
        request.setSplitType(SplitType.EQUAL_ALL);
        request.setCurrency("inr");

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currency").value("INR"));
    }

    @Test
    void getBalances_invalidCurrency_returns400() throws Exception {
        Long groupId = createGroup("Bad Balance Currency", null);
        addMember(groupId, "Alice");

        mockMvc.perform(get("/api/groups/{groupId}/balances", groupId)
                        .param("currency", "ZZZ"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Invalid currency code")));
    }

    @Test
    void getSettlements_withCurrencyParam_shouldReturnCurrencyInResponse() throws Exception {
        Long groupId = createGroup("Settlement Currency", null);
        MemberResponse alice = addMember(groupId, "Alice");
        MemberResponse bob = addMember(groupId, "Bob");

        addCustomExpense(groupId, alice.getId(), bob.getId(), "100.00", "Alice pays");

        mockMvc.perform(get("/api/groups/{groupId}/settlements", groupId)
                        .param("currency", "INR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].currency").value("INR"))
                .andExpect(jsonPath("$[0].fromMemberName").value("Bob"));
    }

    @Test
    void getBalances_shouldIncludeBalancesByCurrency() throws Exception {
        Long groupId = createGroup("Native Balances", null);
        MemberResponse alice = addMember(groupId, "Alice");
        MemberResponse bob = addMember(groupId, "Bob");

        addCustomExpenseInCurrency(groupId, alice.getId(), bob.getId(), "100.00", "USD", "USD expense");

        MvcResult result = mockMvc.perform(get("/api/groups/{groupId}/balances", groupId)
                        .param("currency", "INR"))
                .andExpect(status().isOk())
                .andReturn();

        List<BalanceResponse> balances = objectMapper.readValue(
                result.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, BalanceResponse.class));

        BalanceResponse aliceBalance = balances.stream()
                .filter(balance -> balance.getMemberName().equals("Alice"))
                .findFirst()
                .orElseThrow();

        assertThat(aliceBalance.getBalancesByCurrency()).containsKey("USD");
        assertThat(aliceBalance.getBalancesByCurrency().get("USD")).isEqualByComparingTo("100.00");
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

    private void addCustomExpenseInCurrency(Long groupId, Long payerId, Long beneficiaryId,
                                            String amount, String currency, String description) throws Exception {
        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription(description);
        request.setAmount(new BigDecimal(amount));
        request.setPayerId(payerId);
        request.setSplitType(SplitType.CUSTOM);
        request.setCurrency(currency);

        SplitShareRequest split = new SplitShareRequest();
        split.setMemberId(beneficiaryId);
        split.setShareAmount(new BigDecimal(amount));
        request.setSplits(List.of(split));

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    private void addCustomExpense(Long groupId, Long payerId, Long beneficiaryId,
                                  String amount, String description) throws Exception {
        CreateExpenseRequest request = new CreateExpenseRequest();
        request.setDescription(description);
        request.setAmount(new BigDecimal(amount));
        request.setPayerId(payerId);
        request.setSplitType(SplitType.CUSTOM);
        request.setCurrency("INR");

        SplitShareRequest split = new SplitShareRequest();
        split.setMemberId(beneficiaryId);
        split.setShareAmount(new BigDecimal(amount));
        request.setSplits(List.of(split));

        mockMvc.perform(post("/api/groups/{groupId}/expenses", groupId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    private List<BalanceResponse> getBalances(Long groupId) throws Exception {
        MvcResult balanceResult = mockMvc.perform(get("/api/groups/{groupId}/balances", groupId))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readValue(
                balanceResult.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, BalanceResponse.class));
    }

    private List<SettlementResponse> getSettlements(Long groupId) throws Exception {
        MvcResult settlementResult = mockMvc.perform(get("/api/groups/{groupId}/settlements", groupId))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readValue(
                settlementResult.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, SettlementResponse.class));
    }

    private BigDecimal findBalance(List<BalanceResponse> balances, String memberName) {
        return balances.stream()
                .filter(balance -> balance.getMemberName().equals(memberName))
                .findFirst()
                .orElseThrow()
                .getNetBalance();
    }
}
