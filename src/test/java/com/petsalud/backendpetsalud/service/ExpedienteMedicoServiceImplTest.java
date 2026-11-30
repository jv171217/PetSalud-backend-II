package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.ExpedienteMedico;
import com.petsalud.backendpetsalud.entity.Mascota;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.repository.ExpedienteMedicoRepository;
import com.petsalud.backendpetsalud.repository.MascotaRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpedienteMedicoServiceImplTest {

    @Mock
    private ExpedienteMedicoRepository expedienteMedicoRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private ExpedienteMedicoServiceImpl expedienteMedicoService;

    private Mascota mascota;
    private Usuario veterinario;

    @BeforeEach
    void setUp() {
        mascota = Mascota.builder().id(5L).nombre("Luna").especie("Gato").build();
        veterinario = Usuario.builder().id(3L).nombre("Dr. Soto").rol(Rol.VETERINARIO).build();
    }

    @Test
    @DisplayName("Debe registrar un expediente médico completo con fecha y veterinario")
    void agregarRegistro_Exito() {
        ExpedienteMedico nuevo = ExpedienteMedico.builder()
                .descripcion("Paciente con decaimiento leve")
                .diagnostico("Gastritis aguda")
                .tratamiento("Omeprazol 10mg cada 24h por 5 días")
                .build();

        when(mascotaRepository.findById(5L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(veterinario));
        when(expedienteMedicoRepository.save(any(ExpedienteMedico.class))).thenAnswer(inv -> {
            ExpedienteMedico saved = inv.getArgument(0);
            saved.setId(50L);
            return saved;
        });

        ExpedienteMedico resultado = expedienteMedicoService.agregarRegistro(5L, 3L, nuevo);

        assertNotNull(resultado.getId());
        assertNotNull(resultado.getFecha());
        assertEquals(mascota, resultado.getMascota());
        assertEquals(veterinario, resultado.getVeterinario());
        assertEquals("Gastritis aguda", resultado.getDiagnostico());
        verify(expedienteMedicoRepository).save(nuevo);
    }

    @Test
    @DisplayName("Debe lanzar excepción si la mascota no existe al crear expediente")
    void agregarRegistro_MascotaNoEncontrada() {
        when(mascotaRepository.findById(404L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> expedienteMedicoService.agregarRegistro(404L, 3L, new ExpedienteMedico()));

        assertEquals("Mascota no encontrada", ex.getMessage());
        verify(expedienteMedicoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe lanzar excepción si el veterinario no existe al crear expediente")
    void agregarRegistro_VeterinarioNoEncontrado() {
        when(mascotaRepository.findById(5L)).thenReturn(Optional.of(mascota));
        when(usuarioRepository.findById(404L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> expedienteMedicoService.agregarRegistro(5L, 404L, new ExpedienteMedico()));

        assertEquals("Veterinario no encontrado", ex.getMessage());
        verify(expedienteMedicoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe listar expedientes por mascota, obtener por ID y eliminar registro")
    void consultasYEliminacion_Exito() {
        ExpedienteMedico exp = ExpedienteMedico.builder().id(50L).mascota(mascota).diagnostico("Sano").build();
        when(expedienteMedicoRepository.findById(50L)).thenReturn(Optional.of(exp));
        when(expedienteMedicoRepository.findByMascotaId(5L)).thenReturn(List.of(exp));

        assertEquals("Sano", expedienteMedicoService.obtenerRegistroPorId(50L).orElseThrow().getDiagnostico());
        assertEquals(1, expedienteMedicoService.listarRegistrosPorMascota(5L).size());

        expedienteMedicoService.eliminarRegistro(50L);
        verify(expedienteMedicoRepository).deleteById(50L);
    }
}