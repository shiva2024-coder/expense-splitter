package com.expensesplitter.controller;

import com.expensesplitter.dto.CreateMemberRequest;
import com.expensesplitter.dto.MemberResponse;
import com.expensesplitter.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for members within an expense group.
 * <p>
 * Members are the people who pay for and share expenses. A member must belong to
 * exactly one group and is referenced when recording expenses and calculating balances.
 */
@RestController
@RequestMapping("/api/groups/{groupId}/members")
@Tag(
        name = "Members",
        description = "Add and list people in an expense group. Members are required before "
                + "expenses can be split or balances can be calculated."
)
public class MemberController {

    private final MemberService memberService;

    /**
     * Creates the controller with the member service dependency.
     *
     * @param memberService handles member business logic
     */
    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    /**
     * Adds a new member to the given group.
     *
     * @param groupId identifier of the group the member belongs to
     * @param request member display name
     * @return the created member with its generated identifier
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Add a member",
            description = "Registers a person in an expense group. The returned member id is "
                    + "used as payer or split participant when recording expenses."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Member added successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload"),
            @ApiResponse(responseCode = "404", description = "Group not found")
    })
    public MemberResponse addMember(
            @Parameter(description = "Unique identifier of the expense group", example = "1")
            @PathVariable Long groupId,
            @Valid @RequestBody CreateMemberRequest request) {
        return memberService.addMember(groupId, request);
    }

    /**
     * Lists all members in the given group.
     *
     * @param groupId identifier of the group whose members should be returned
     * @return members belonging to the group
     */
    @GetMapping
    @Operation(
            summary = "List members",
            description = "Returns every member in the specified group. Useful for choosing "
                    + "payers and split participants when creating expenses."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Members retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Group not found")
    })
    public List<MemberResponse> getMembers(
            @Parameter(description = "Unique identifier of the expense group", example = "1")
            @PathVariable Long groupId) {
        return memberService.getMembers(groupId);
    }
}
