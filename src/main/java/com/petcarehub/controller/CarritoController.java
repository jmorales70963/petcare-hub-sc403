package com.petcarehub.controller;

import com.petcarehub.dao.ProductoDao;
import com.petcarehub.domain.ItemCarrito;
import com.petcarehub.domain.Producto;
import com.petcarehub.service.CarritoService;
import com.petcarehub.service.PdfReporteService;
import jakarta.servlet.http.HttpSession;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/carrito")
public class CarritoController {

    @Autowired
    private CarritoService carritoService;

    @Autowired
    private ProductoDao productoDao;

    @Autowired
    private PdfReporteService pdfReporteService;

    @ModelAttribute("totalCarrito")
    public int totalCarrito() {
        return carritoService.getCantidadTotalItems();
    }

    @GetMapping("")
    public String verCarrito(Model model) {
        model.addAttribute("items", carritoService.getItems());
        model.addAttribute("total", carritoService.getTotal());
        model.addAttribute("iva", carritoService.getIvaIncluido());
        return "carrito/vista";
    }

    @PostMapping("/agregar")
    public String agregarAlCarrito(
            @RequestParam("idProducto") Long idProducto,
            @RequestParam(value = "cantidad", defaultValue = "1") int cantidad) {
        Producto prod = productoDao.findById(idProducto).orElse(null);
        if (prod != null) {
            carritoService.agregarProducto(prod, cantidad);
        }
        return "redirect:/carrito";
    }

    @PostMapping("/actualizar")
    public String actualizarCantidad(
            @RequestParam("idProducto") Long idProducto,
            @RequestParam("delta") int delta) {
        carritoService.actualizarCantidad(idProducto, delta);
        return "redirect:/carrito";
    }

    @PostMapping("/confirmar")
    public String confirmarCompra(
            @RequestParam(value = "metodoPago", defaultValue = "Tarjeta terminada en 4589") String metodoPago,
            HttpSession session,
            RedirectAttributes flash) {

        List<ItemCarrito> copiaItems = new ArrayList<>(carritoService.getItems());
        Number totalOrden = carritoService.getTotal();
        Number ivaOrden = carritoService.getIvaIncluido();
        String numeroOrden = "PCH-" + (System.currentTimeMillis() % 1000000);

        boolean exito = carritoService.procesarCheckout();
        if (exito) {
            session.setAttribute("ultimaOrdenItems", copiaItems);
            session.setAttribute("ultimaOrdenTotal", totalOrden);
            session.setAttribute("ultimaOrdenIva", ivaOrden);
            session.setAttribute("ultimaOrdenNumero", numeroOrden);
            session.setAttribute("ultimaOrdenPago", metodoPago);

            flash.addFlashAttribute("exito", "¡Orden #" + numeroOrden + " procesada con éxito! El stock ha sido actualizado en MySQL.");
            flash.addFlashAttribute("ordenConfirmada", true);
        } else {
            flash.addFlashAttribute("error", "Stock insuficiente en bodega para completar la transacción.");
        }
        return "redirect:/carrito";
    }

    @GetMapping("/factura-pdf")
    @SuppressWarnings("unchecked")
    public ResponseEntity<byte[]> descargarFacturaPdf(HttpSession session, Principal principal) {
        String cliente = (principal != null) ? principal.getName() : "Cliente Invitado";

        List<ItemCarrito> items;
        Number total;
        Number iva;
        String numeroOrden;
        String metodoPago;

        if (!carritoService.getItems().isEmpty()) {
            items = new ArrayList<>(carritoService.getItems());
            total = carritoService.getTotal();
            iva = carritoService.getIvaIncluido();
            numeroOrden = "PROFORMA-PCH";
            metodoPago = "Pendiente de confirmacion";
        } else if (session.getAttribute("ultimaOrdenItems") != null) {
            items = (List<ItemCarrito>) session.getAttribute("ultimaOrdenItems");
            total = (Number) session.getAttribute("ultimaOrdenTotal");
            iva = (Number) session.getAttribute("ultimaOrdenIva");
            numeroOrden = (String) session.getAttribute("ultimaOrdenNumero");
            metodoPago = (String) session.getAttribute("ultimaOrdenPago");
        } else {
            return ResponseEntity.noContent().build();
        }

        byte[] pdfBytes = pdfReporteService.generarFacturaCompra(
                items, total, iva, numeroOrden, metodoPago, cliente);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename("Comprobante-" + numeroOrden + ".pdf").build());

        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }
}