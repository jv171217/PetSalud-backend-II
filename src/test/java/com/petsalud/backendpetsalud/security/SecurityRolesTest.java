package com.petsalud.backendpetsalud.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.service.CitaService;
import com.petsalud.backendpetsalud.service.ExpedienteMedicoService;
import com.petsalud.backendpetsalud.service.MascotaService;
import com.petsalud.backendpetsalud.service.VentaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityRolesTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioDetailsService usuarioDetailsService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private UsuarioRepository usuarioRepository;

    @MockBean
    private ExpedienteMedicoService expedienteMedicoService;

    @MockBean
    private CitaService citaService;

    @MockBean
    private MascotaService mascotaService;

    @MockBean
    private VentaService ventaService;

    @Test
    @DisplayName("Autenticación: UsuarioDetailsService carga credenciales y rol correctamente")
    void autenticarUsuario_Exito() {
        String hash = passwordEncoder.encode("ClaveSegura123");
        Usuario vet = Usuario.builder()
                .id(1L)
                .email("vet@petsalud.cl")
                .password(hash)
                .rol(Rol.VETERINARIO)
                .build();
        when(usuarioRepository.findByEmail("vet@petsalud.cl")).thenReturn(Optional.of(vet));

        UserDetails details = usuarioDetailsService.loadUserByUsername("vet@petsalud.cl");

        assertEquals("vet@petsalud.cl", details.getUsername());
        assertTrue(passwordEncoder.matches("ClaveSegura123", details.getPassword()));
        assertTrue(details.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("VETERINARIO")));
    }

    @Test
    @DisplayName("Autenticación: lanza UsernameNotFoundException si el correo no existe")
    void autenticarUsuario_NoExiste() {
        when(usuarioRepository.findByEmail("inexistente@petsalud.cl")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> usuarioDetailsService.loadUserByUsername("inexistente@petsalud.cl"));
    }

    @Test
    @DisplayName("Seguridad: petición sin credenciales debe retornar 401 Unauthorized")
    void accesoSinAutenticar_Retorna401() throws Exception {
        mockMvc.perform(get("/api/expedientes/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "cliente@petsalud.cl", authorities = {"CLIENTE"})
    @DisplayName("Rol CLIENTE: puede agendar cita (200) pero tiene bloqueado crear ficha médica (403)")
    void permisosRolCliente() throws Exception {
        when(citaService.agendarCita(eq(1L), eq(2L), any(LocalDateTime.class), eq("Control")))
                .thenReturn(Cita.builder().id(10L).estado("Agendada").build());

        // Permitido: agendar cita
        mockMvc.perform(post("/api/citas")
                        .param("mascotaId", "1")
                        .param("veterinarioId", "2")
                        .param("fechaHora", "2026-12-15T11:00:00")
                        .param("motivo", "Control"))
                .andExpect(status().isOk());

        // Bloqueado (403): crear expediente médico
        ExpedienteMedico registro = ExpedienteMedico.builder().diagnostico("Test").build();
        mockMvc.perform(post("/api/expedientes")
                        .param("mascotaId", "1")
                        .param("veterinarioId", "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registro)))
                .andExpect(status().isForbidden());

        // Bloqueado (403): listar todas las ventas globales
        mockMvc.perform(get("/api/ventas"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "vet@petsalud.cl", authorities = {"VETERINARIO"})
    @DisplayName("Rol VETERINARIO: puede crear ficha clínica y actualizar cita (200), pero no eliminar mascota (403)")
    void permisosRolVeterinario() throws Exception {
        ExpedienteMedico registro = ExpedienteMedico.builder()
                .descripcion("Chequeo")
                .diagnostico("Otitis")
                .tratamiento("Gotas óticas")
                .build();

        when(expedienteMedicoService.agregarRegistro(eq(1L), eq(2L), any(ExpedienteMedico.class)))
                .thenReturn(registro);
        when(citaService.actualizarEstadoCita(10L, "Completada"))
                .thenReturn(Cita.builder().id(10L).estado("Completada").build());

        // Permitido: registrar expediente médico
        mockMvc.perform(post("/api/expedientes")
                        .param("mascotaId", "1")
                        .param("veterinarioId", "2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registro)))
                .andExpect(status().isOk());

        // Permitido: actualizar estado de cita
        mockMvc.perform(put("/api/citas/10/estado")
                        .param("estado", "Completada"))
                .andExpect(status().isOk());

        // Bloqueado (403): eliminar mascota (solo ADMIN)
        mockMvc.perform(delete("/api/mascotas/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@petsalud.cl", authorities = {"ADMIN"})
    @DisplayName("Rol ADMIN: tiene acceso total a ventas globales (200) y eliminación de registros (204)")
    void permisosRolAdmin() throws Exception {
        when(ventaService.listarTodasLasVentas())
                .thenReturn(List.of(Venta.builder().id(1L).total(new BigDecimal("15000")).build()));

        mockMvc.perform(get("/api/ventas"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/mascotas/1"))
                .andExpect(status().isNoContent());
    }
}