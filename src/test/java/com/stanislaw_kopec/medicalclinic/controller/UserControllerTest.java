package com.stanislaw_kopec.medicalclinic.controller;

import com.stanislaw_kopec.medicalclinic.dto.UpdatePasswordDTO;
import com.stanislaw_kopec.medicalclinic.dto.UserDTO;
import com.stanislaw_kopec.medicalclinic.exception.EmailAlreadyInUseException;
import com.stanislaw_kopec.medicalclinic.exception.UserHasPatientException;
import com.stanislaw_kopec.medicalclinic.exception.UserNotFoundException;
import com.stanislaw_kopec.medicalclinic.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class UserControllerTest {

    private final Pageable pageable = PageRequest.of(0, 20, Sort.by("id"));

    private static final String USER_JSON = """
            {"email":"jan@example.com","password":"Password123","firstName":"Jan","lastName":"Kowalski","phoneNumber":"123456789"}
            """;
    private final UserDTO request = new UserDTO(null, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789");
    private final UserDTO response = new UserDTO(1L, "jan@example.com", "Password123", "Jan", "Kowalski", "123456789");

    @MockitoBean
    private UserService userService;
    @Autowired
    private MockMvc mockMvc;

    @Test
    void get_UserFound_ReturnsUserWithoutPassword() throws Exception {
        //given
        when(userService.get(1L)).thenReturn(response);

        //when and then
        mockMvc.perform(get("/users/{id}", 1L)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("jan@example.com"))
                .andExpect(jsonPath("$.firstName").value("Jan"))
                .andExpect(jsonPath("$.lastName").value("Kowalski"))
                .andExpect(jsonPath("$.phoneNumber").value("123456789"))
                .andExpect(jsonPath("$.password").doesNotExist());
        verify(userService).get(1L);
    }

    @Test
    void get_UserNotFound_ReturnsNotFound() throws Exception {
        //given
        when(userService.get(1L)).thenThrow(new UserNotFoundException(1L));

        //when and then
        mockMvc.perform(get("/users/{id}", 1L)).andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("User with id 1 not found"));
    }

    @Test
    void getAll_UsersExist_ReturnsUsers() throws Exception {
        //given
        when(userService.findAll(pageable)).thenReturn(new PageImpl<>(List.of(response), pageable, 1));

        //when and then
        mockMvc.perform(get("/users")).andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].email").value("jan@example.com")).andExpect(jsonPath("$.content[0].password").doesNotExist());
    }

    @Test
    void getAll_NoUsers_ReturnsEmptyList() throws Exception {
        //given
        when(userService.findAll(pageable)).thenReturn(Page.empty(pageable));

        //when and then
        mockMvc.perform(get("/users")).andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(0)));
        verify(userService).findAll(pageable);
    }

    @Test
    void create_DataCorrect_ReturnsCreatedAndUser() throws Exception {
        //given
        when(userService.create(request)).thenReturn(response);

        //when and then
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(USER_JSON))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.email").value("jan@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
        verify(userService).create(request);
    }

    @Test
    void create_EmailInUse_ReturnsConflict() throws Exception {
        //given
        when(userService.create(request)).thenThrow(new EmailAlreadyInUseException("Email already in use"));

        //when and then
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(USER_JSON))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("Email already in use"));
    }

    @Test
    void create_BlankEmail_ReturnsBadRequest() throws Exception {
        //given
        String invalidJson = USER_JSON.replace("jan@example.com", " ");

        //when and then
        mockMvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(invalidJson)).andExpect(status().isBadRequest());
    }

    @Test
    void update_DataCorrect_ReturnsUpdatedUser() throws Exception {
        //given
        when(userService.edit(request, 1L)).thenReturn(response);

        //when and then
        mockMvc.perform(put("/users/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(USER_JSON))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.password").doesNotExist());
        verify(userService).edit(request, 1L);
    }

    @Test
    void update_UserNotFound_ReturnsNotFound() throws Exception {
        //given
        when(userService.edit(request, 1L)).thenThrow(new UserNotFoundException(1L));

        //when and then
        mockMvc.perform(put("/users/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(USER_JSON))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("User with id 1 not found"));
    }

    @Test
    void update_EmailInUse_ReturnsConflict() throws Exception {
        //given
        when(userService.edit(request, 1L)).thenThrow(new EmailAlreadyInUseException("Email already in use"));

        //when and then
        mockMvc.perform(put("/users/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(USER_JSON))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("Email already in use"));
    }

    @Test
    void update_BlankName_ReturnsBadRequest() throws Exception {
        //given
        String invalidJson = USER_JSON.replace("\"Jan\"", "\" \"");

        //when and then
        mockMvc.perform(put("/users/{id}", 1L).contentType(MediaType.APPLICATION_JSON).content(invalidJson)).andExpect(status().isBadRequest());
    }

    @Test
    void delete_UserWithoutPatient_ReturnsNoContent() throws Exception {
        //given
        //when and then
        mockMvc.perform(delete("/users/{id}", 1L)).andExpect(status().isNoContent()).andExpect(content().string(""));
        verify(userService).delete(1L);
    }

    @Test
    void delete_UserNotFound_ReturnsNotFound() throws Exception {
        //given
        doThrow(new UserNotFoundException(1L)).when(userService).delete(1L);

        //when and then
        mockMvc.perform(delete("/users/{id}", 1L)).andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("User with id 1 not found"));
    }

    @Test
    void delete_UserHasPatient_ReturnsConflict() throws Exception {
        //given
        doThrow(new UserHasPatientException(1L)).when(userService).delete(1L);

        //when and then
        mockMvc.perform(delete("/users/{id}", 1L)).andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("Cannot delete user with id 1 while a patient profile exists"));
    }

    @Test
    void updatePassword_DataCorrect_ReturnsNoContent() throws Exception {
        //given
        //when and then
        mockMvc.perform(patch("/users/{id}/password", 1L).contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"NewPassword123\"}"))
                .andExpect(status().isNoContent()).andExpect(content().string(""));
        verify(userService).updatePassword(1L, new UpdatePasswordDTO("NewPassword123"));
    }

    @Test
    void updatePassword_UserNotFound_ReturnsNotFound() throws Exception {
        //given
        doThrow(new UserNotFoundException(1L)).when(userService).updatePassword(1L, new UpdatePasswordDTO("NewPassword123"));

        //when and then
        mockMvc.perform(patch("/users/{id}/password", 1L).contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"NewPassword123\"}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("User with id 1 not found"));
    }

    @Test
    void updatePassword_BlankPassword_ReturnsBadRequest() throws Exception {
        //given
        //when and then
        mockMvc.perform(patch("/users/{id}/password", 1L).contentType(MediaType.APPLICATION_JSON).content("{\"password\":\" \"}")).andExpect(status().isBadRequest());
    }

}
