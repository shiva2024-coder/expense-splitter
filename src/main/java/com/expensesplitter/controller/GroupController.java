package com.expensesplitter.controller;

import com.expensesplitter.dto.CreateGroupRequest;
import com.expensesplitter.dto.GroupResponse;
import com.expensesplitter.service.GroupService;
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
 * REST endpoints for expense groups.
 * <p>
 * A group is the top-level container for members, shared expenses, and balance
 * calculations. Every other resource in the API is scoped to a group.
 */
@RestController
@RequestMapping("/api/groups")
@Tag(
        name = "Groups",
        description = "Create and browse expense groups. A group is the shared workspace "
                + "where members record expenses and view balances."
)
public class GroupController {

    private final GroupService groupService;

    /**
     * Creates the controller with the group service dependency.
     *
     * @param groupService handles group business logic
     */
    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    /**
     * Creates a new expense group.
     *
     * @param request group name and optional description
     * @return the created group with its generated identifier
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Create a group",
            description = "Creates a new expense group that members and expenses can be added to. "
                    + "Returns the generated group id for use in subsequent requests."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Group created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload")
    })
    public GroupResponse createGroup(@Valid @RequestBody CreateGroupRequest request) {
        return groupService.createGroup(request);
    }

    /**
     * Returns every expense group in the system.
     *
     * @return all groups ordered by creation
     */
    @GetMapping
    @Operation(
            summary = "List groups",
            description = "Returns all expense groups. Use this to browse existing groups "
                    + "before adding members or recording expenses."
    )
    @ApiResponse(responseCode = "200", description = "Groups retrieved successfully")
    public List<GroupResponse> getAllGroups() {
        return groupService.getAllGroups();
    }

    /**
     * Returns a single group by id.
     *
     * @param groupId identifier of the group to retrieve
     * @return group details including name, description, and creation time
     */
    @GetMapping("/{groupId}")
    @Operation(
            summary = "Get a group",
            description = "Returns details for one expense group. Use this to confirm a group "
                    + "exists before managing its members or expenses."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Group found"),
            @ApiResponse(responseCode = "404", description = "Group not found")
    })
    public GroupResponse getGroup(
            @Parameter(description = "Unique identifier of the expense group", example = "1")
            @PathVariable Long groupId) {
        return groupService.getGroup(groupId);
    }
}
