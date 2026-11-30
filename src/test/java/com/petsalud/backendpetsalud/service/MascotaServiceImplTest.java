package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.*;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MascotaServiceImplTest {

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private MascotaServiceImpl mascotaService;

    private Usuario propietario;

    @BeforeEach
    void setUp() {
        propietario = Usuario.builder()
                .id(1L)
                .nombre("María")
                .email("maria@petsalud.cl")
                .rol(Rol.CLIENTE)
                .build();
    }

    @Test
    @DisplayName("Debe registrar mascota asignándola correctamente a su propietario")
    void registrarMascota_Exito() {
        Mascota nueva = Mascota.builder()
                .nombre("Max")
                .especie("Perro")
                .raza("Labrador")
                .fechaNacimiento(LocalDate.of(2023, 5, 12))
                .sexo("Macho")
                .build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(propietario));
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(inv -> {
            Mascota m = inv.getArgument(0);
            m.setId(20L);
            return m;
        });

        Mascota guardada = mascotaService.registrarMascota(nueva, 1L);

        assertEquals(20L, guardada.getId());
        assertEquals(propietario, guardada.getPropietario());
        assertEquals("Max", guardada.getNombre());
        verify(mascotaRepository).save(nueva);
    }

    @Test
    @DisplayName("Debe lanzar excepción si el propietario no existe al registrar mascota")
    void registrarMascota_PropietarioNoEncontrado() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> mascotaService.registrarMascota(new Mascota(), 99L));

        assertEquals("Propietario no encontrado", ex.getMessage());
        verify(mascotaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe actualizar perfil de mascota manteniendo consistencia con citas y fichas")
    void actualizarMascotaYConsistenciaRelaciones_Exito() {
        Cita cita = Cita.builder().id(1L).estado("Agendada").build();
        ExpedienteMedico ficha = ExpedienteMedico.builder().id(2L).diagnostico("Vacunación").build();

        Mascota existente = Mascota.builder()
                .id(20L)
                .nombre("Max")
                .especie("Perro")
                .raza("Mestizo")
                .propietario(propietario)
                .citas(List.of(cita))
                .expedientesMedicos(List.of(ficha))
                .build();

        Mascota cambios = Mascota.builder()
                .nombre("Max Jr")
                .especie("Perro")
                .raza("Labrador")
                .fechaNacimiento(LocalDate.of(2023, 5, 12))
                .sexo("Macho")
                .build();

        when(mascotaRepository.findById(20L)).thenReturn(Optional.of(existente));
        when(mascotaRepository.save(any(Mascota.class))).thenAnswer(inv -> inv.getArgument(0));

        Mascota actualizada = mascotaService.actualizarMascota(20L, cambios);

        assertEquals("Max Jr", actualizada.getNombre());
        assertEquals("Labrador", actualizada.getRaza());
        assertEquals(1, actualizada.getCitas().size());
        assertEquals(1, actualizada.getExpedientesMedicos().size());
    }

    @Test
    @DisplayName("Debe lanzar excepción al intentar actualizar una mascota inexistente")
    void actualizarMascota_NoEncontrada() {
        when(mascotaRepository.findById(77L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> mascotaService.actualizarMascota(77L, new Mascota()));
    }

    @Test
    @DisplayName("Debe listar mascotas por propietario, consultar por ID y eliminar")
    void consultasYEliminacion_Exito() {
        Mascota m = Mascota.builder().id(20L).nombre("Max").propietario(propietario).build();
        when(mascotaRepository.findById(20L)).thenReturn(Optional.of(m));
        when(mascotaRepository.findByPropietarioId(1L)).thenReturn(List.of(m));

        assertTrue(mascotaService.obtenerMascotaPorId(20L).isPresent());
        assertEquals(1, mascotaService.listarMascotasPorPropietario(1L).size());

        mascotaService.eliminarMascota(20L);
        verify(mascotaRepository).deleteById(20L);
    }
}