package com.petcarehub.controller;

import com.petcarehub.dao.ProductoDao;
import com.petcarehub.service.PdfReporteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ReportePdfController {

    @Autowired
    private ProductoDao productoDao;

    @Autowired
    private PdfReporteService pdfReporteService;

    @GetMapping("/admin/reporte-inventario-pdf")
    public ResponseEntity<byte[]> descargarReporteInventario() {
        byte[] pdfBytes = pdfReporteService.generarReporteInventario(productoDao.findAll());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename("Reporte-Inventario-PetCareHub.pdf").build());

        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }
}
