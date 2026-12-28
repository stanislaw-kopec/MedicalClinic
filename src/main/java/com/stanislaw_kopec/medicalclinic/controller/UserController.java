package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.PageDTO;
import com.stanislaw_kopec.medicalclinic.dto.UpdatePasswordDTO;
import com.stanislaw_kopec.medicalclinic.dto.UserDTO;
import com.stanislaw_kopec.medicalclinic.exception.ErrorMessage;
import com.stanislaw_kopec.medicalclinic.service.UserService;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    @Operation(summary = "List users")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User page", useReturnTypeSchema = true, content = @Content(mediaType = "application/json"))
    })
    @GetMapping
    public PageDTO<UserDTO> getAll(@ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return PageDTO.from(userService.findAll(pageable));
    }

    @Operation(summary = "Get a user by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User found", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "400", description = "Invalid user ID", content = @Content),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @GetMapping("/{id}")
    public UserDTO get(@Parameter(description = "user ID", example = "1") @PathVariable Long id) {
        return userService.get(id);
    }

    @Operation(summary = "Create a user")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "User created", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "400", description = "Invalid user data", content = @Content),
            @ApiResponse(responseCode = "409", description = "Email already in use", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDTO create(@io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "User to create", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserDTO.class),
                    examples = @ExampleObject(value = "{\"email\":\"jan@example.com\",\"password\":\"Password123\",\"firstName\":\"Jan\",\"lastName\":\"Kowalski\",\"phoneNumber\":\"123456789\"}")))
            @Valid @RequestBody UserDTO request) {
        return userService.create(request);
    }

    @Operation(summary = "Update a user")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User updated", useReturnTypeSchema = true, content = @Content(mediaType = "application/json")),
            @ApiResponse(responseCode = "400", description = "Invalid user ID or data", content = @Content),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "Email already in use", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PutMapping("/{id}")
    public UserDTO update(@Parameter(description = "user ID", example = "1") @PathVariable Long id, @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Complete user data to replace the current values", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UserDTO.class),
                    examples = @ExampleObject(value = "{\"email\":\"jan@example.com\",\"password\":\"NewPassword123\",\"firstName\":\"Jan\",\"lastName\":\"Kowalski\",\"phoneNumber\":\"123456789\"}")))
            @Valid @RequestBody UserDTO request) {
        return userService.edit(request, id);
    }

    @Operation(summary = "Delete a user")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "User deleted", content = @Content),
            @ApiResponse(responseCode = "400", description = "Invalid user ID", content = @Content),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "User has a patient or doctor profile", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@Parameter(description = "user ID", example = "1") @PathVariable Long id) {
        userService.delete(id);
    }

    @Operation(summary = "Update a user's password")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Password updated", content = @Content),
            @ApiResponse(responseCode = "400", description = "Invalid user ID or password", content = @Content),
            @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PatchMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updatePassword(@Parameter(description = "user ID", example = "1") @PathVariable Long id, @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "New non-blank password", required = true,
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = UpdatePasswordDTO.class),
                    examples = @ExampleObject(value = "{\"password\":\"NewPassword123\"}")))
            @Valid @RequestBody UpdatePasswordDTO request) {
        userService.updatePassword(id, request);
    }
}
