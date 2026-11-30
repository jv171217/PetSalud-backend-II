package com.petsalud.backendpetsalud.service;

import com.petsalud.backendpetsalud.entity.Producto;
import com.petsalud.backendpetsalud.entity.Rol;
import com.petsalud.backendpetsalud.entity.Usuario;
import com.petsalud.backendpetsalud.entity.Venta;
import com.petsalud.backendpetsalud.repository.ProductoRepository;
import com.petsalud.backendpetsalud.repository.UsuarioRepository;
import com.petsalud.backendpetsalud.repository.VentaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VentaServiceImplTest {

    @Mock
    private VentaRepository ventaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private VentaServiceImpl ventaService;

    private Usuario cliente;
    private Producto antiparasitario;
    private Producto alimento;

    @BeforeEach
    void setUp() {
        cliente = Usuario.builder()
                .id(1L)
                .nombre("Pedro")
                .email("pedro@petsalud.cl")
                .rol(Rol.CLIENTE)
                .build();

        antiparasitario = Producto.builder()
                .id(101L)
                .nombre("Bravecto Perro")
                .categoria("Medicamentos")
                .precio(new BigDecimal("25000"))
                .stock(5)
                .build();

        alimento = Producto.builder()
                .id(102L)
                .nombre("Alimento Premium 10kg")
                .categoria("Alimentos")
                .precio(new BigDecimal("35500"))
                .stock(2)
                .build();
    }

    @Test
    @DisplayName("Debe realizar venta, calcular total exacto y descontar stock de productos")
    void realizarVenta_Exito() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(List.of(101L, 102L))).thenReturn(List.of(antiparasitario, alimento));
        when(ventaRepository.save(any(Venta.class))).thenAnswer(inv -> {
            Venta v = inv.getArgument(0);
            v.setId(900L);
            return v;
        });

        Venta venta = ventaService.realizarVenta(1L, List.of(101L, 102L));

        assertEquals(900L, venta.getId());
        assertEquals(new BigDecimal("60500"), venta.getTotal());
        assertEquals(cliente, venta.getUsuario());
        assertEquals(2, venta.getProductos().size());
        assertEquals(4, antiparasitario.getStock());
        assertEquals(1, alimento.getStock());
        verify(productoRepository, times(2)).save(any(Producto.class));
        verify(ventaRepository, times(1)).save(any(Venta.class));
    }

    @Test
    @DisplayName("Debe rechazar la venta cuando un producto tiene stock 0")
    void realizarVenta_SinStock() {
        antiparasitario.setStock(0);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(List.of(101L))).thenReturn(List.of(antiparasitario));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(1L, List.of(101L)));

        assertTrue(ex.getMessage().contains("no tiene stock disponible"));
        verify(ventaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe lanzar excepcion si algun ID de producto no existe")
    void realizarVenta_ProductoNoEncontrado() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(productoRepository.findAllById(List.of(101L, 999L))).thenReturn(List.of(antiparasitario));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(1L, List.of(101L, 999L)));

        assertEquals("Algunos productos no fueron encontrados", ex.getMessage());
        verify(ventaRepository, never()).save(any());
    }

    @Test
    @DisplayName("Debe lanzar excepcion si el usuario comprador no existe")
    void realizarVenta_UsuarioNoEncontrado() {
        when(usuarioRepository.findById(88L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> ventaService.realizarVenta(88L, List.of(101L)));

        assertEquals("Usuario no encontrado", ex.getMessage());
    }

    @Test
    @DisplayName("Debe consultar ventas por ID, por usuario y listar todas")
    void consultasVentas_Exito() {
        Venta v = Venta.builder().id(900L).usuario(cliente).total(new BigDecimal("25000")).build();
        when(ventaRepository.findById(900L)).thenReturn(Optional.of(v));
        when(ventaRepository.findByUsuarioId(1L)).thenReturn(List.of(v));
        when(ventaRepository.findAll()).thenReturn(List.of(v));

        assertTrue(ventaService.obtenerVentaPorId(900L).isPresent());
        assertEquals(1, ventaService.listarVentasPorUsuario(1L).size());
        assertEquals(1, ventaService.listarTodasLasVentas().size());
    }
}