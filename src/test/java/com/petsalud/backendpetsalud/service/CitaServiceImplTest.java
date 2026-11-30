package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Cita;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.CitaRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CitaServiceImplTest {

    @Mock
    private CitaRepository citaRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private CitaServiceImpl citaService;

    private Mascota mascota;
    private Usuario veterinario;
    private LocalDateTime fechaCita;

    @BeforeEach
    void setUp() {
        Usuario propietario = Usuario.builder()
                .id(1L)
                .nombre("Carlos")
                .email("carlos@petsalud.cl")
                .rol(Rol.CLIENTE)
                .build();

        mascota = Mascota.builder()
                .id(10L)
                .nombre("Rocky")
                .especie("Perro")
                .propietario(propietario)
                .build();

        veterinario = Usuario.builder()
                .id(2L)
                .nombre("Dra. Ana")
                .email("ana.vet@petsalud.cl")
                .rol(Rol.VETERINARIO)
                .build();

        fechaCita = LocalDateTime.of(2026, 12, 10, 10, 30);
    }

    @Test
    @DisplayName("Debe agendar una cita correctamente en estado 'Agendada'")
    void agendarCita_Exito() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(veterinario));
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> {
            Cita c = inv.getArgument(0);
            c.setId(100L);
            return c;
        });

        Cita resultado = citaService.agendarCita(10L, 2L, fechaCita, "Control anual");

        assertNotNull(resultado);
        assertEquals(100L, resultado.getId());
        assertEquals("Agendada", resultado.getEstado());
        assertEquals("Control anual", resultado.getMotivo());
        assertEquals(mascota, resultado.getMascota());
        assertEquals(veterinario, resultado.getVeterinario());
        verify(citaRepository, times(1)).save(any(Cita.class));
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando la mascota no existe al agendar")
    void agendarCita_MascotaNoEncontrada() {
        when(mascotaRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> citaService.agendarCita(99L, 2L, fechaCita, "Vacuna"));

        assertEquals("Mascota no encontrada", ex.getMessage());
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe lanzar excepción cuando el veterinario no existe al agendar")
    void agendarCita_VeterinarioNoEncontrado() {
        when(mascotaRepository.findById(10L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> citaService.agendarCita(10L, 99L, fechaCita, "Vacuna"));

        assertEquals("Veterinario no encontrado", ex.getMessage());
        verify(citaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe actualizar el estado de la cita a 'Completada'")
    void actualizarEstadoCita_Exito() {
        Cita citaExistente = Cita.builder().id(100L).estado("Agendada").build();
        when(citaRepository.findById(100L)).thenReturn(Optional.of(citaExistente));
        when(citaRepository.save(any(Cita.class))).thenAnswer(inv -> inv.getArgument(0));

        Cita actualizada = citaService.actualizarEstadoCita(100L, "Completada");

        assertEquals("Completada", actualizada.getEstado());
        verify(citaRepository).save(citaExistente);
    }

    @Test
    @DisplayName("Debe lanzar excepción al actualizar estado de una cita inexistente")
    void actualizarEstadoCita_CitaNoEncontrada() {
        when(citaRepository.findById(500L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> citaService.actualizarEstadoCita(500L, "Cancelada"));

        assertEquals("Cita no encontrada", ex.getMessage());
    }

    @Test
    @DisplayName("Debe cancelar (eliminar) una cita por ID y listar por mascota/veterinario/fechas")
    void operacionesConsultaYCancelacion_Exito() {
        Cita c1 = Cita.builder().id(1L).mascota(mascota).veterinario(veterinario).fechaHora(fechaCita).build();
        when(citaRepository.findById(1L)).thenReturn(Optional.of(c1));
        when(citaRepository.findByMascotaId(10L)).thenReturn(List.of(c1));
        when(citaRepository.findByVeterinarioId(2L)).thenReturn(List.of(c1));
        when(citaRepository.findByFechaHoraBetween(any(), any())).thenReturn(List.of(c1));

        assertTrue(citaService.obtenerCitaPorId(1L).isPresent());
        assertEquals(1, citaService.listarCitasPorMascota(10L).size());
        assertEquals(1, citaService.listarCitasPorVeterinario(2L).size());
        assertEquals(1, citaService.listarCitasEntreFechas(fechaCita.minusHours(1), fechaCita.plusHours(1)).size());

        citaService.cancelarCita(1L);
        verify(citaRepository, times(1)).deleteById(1L);
    }
}