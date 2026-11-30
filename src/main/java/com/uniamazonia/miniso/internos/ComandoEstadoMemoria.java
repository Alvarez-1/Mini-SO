package com.uniamazonia.miniso.internos;

import com.uniamazonia.miniso.nucleo.ContextoShell;
import oshi.SystemInfo;
import oshi.hardware.GlobalMemory;
import oshi.hardware.VirtualMemory;

public class ComandoEstadoMemoria implements ComandoInterno {

    private static final double BYTES_POR_MB = 1024.0 * 1024.0;
    private static final double BYTES_POR_GB = 1024.0 * 1024.0 * 1024.0;

    @Override
    public String obtenerNombre() {
        return "mem_status";
    }

    @Override
    public String obtenerDescripcion() {
        return "Muestra el estado de la memoria fisica, virtual y de la JVM en tiempo real.";
    }

    @Override
    public void ejecutar(String[] argumentos, ContextoShell contexto) {
        try {
            SystemInfo sistema = new SystemInfo();
            GlobalMemory memoria = sistema.getHardware().getMemory();
            VirtualMemory memoriaVirtual = memoria.getVirtualMemory();

            imprimirMemoriaFisica(memoria);
            imprimirMemoriaVirtual(memoriaVirtual);
            imprimirMemoriaJvm();
        } catch (Throwable e) {
            System.out.println("Error al consultar metricas de memoria: " + e.getMessage());
        }
    }

    private void imprimirMemoriaFisica(GlobalMemory memoria) {
        long total = memoria.getTotal();
        long disponible = memoria.getAvailable();
        long enUso = Math.max(0L, total - disponible);

        imprimirEncabezado("MEMORIA FISICA DEL SISTEMA");
        imprimirFila("Total", total, total);
        imprimirFila("En uso", enUso, total);
        imprimirFila("Disponible", disponible, total);
    }

    private void imprimirMemoriaVirtual(VirtualMemory memoriaVirtual) {
        long swapTotal = memoriaVirtual.getSwapTotal();
        long swapEnUso = memoriaVirtual.getSwapUsed();
        long swapDisponible = Math.max(0L, swapTotal - swapEnUso);
        long virtualComprometida = memoriaVirtual.getVirtualInUse();
        long virtualMaxima = memoriaVirtual.getVirtualMax();

        imprimirEncabezado("MEMORIA VIRTUAL Y PAGINACION");
        imprimirFila("Swap Total", swapTotal, swapTotal);
        imprimirFila("Swap En uso", swapEnUso, swapTotal);
        imprimirFila("Swap Disponible", swapDisponible, swapTotal);
        imprimirFila("Virtual Comprometida", virtualComprometida, virtualMaxima);
        imprimirFila("Virtual Limite Compromiso", virtualMaxima, virtualMaxima);
    }

    private void imprimirMemoriaJvm() {
        Runtime entorno = Runtime.getRuntime();
        long heapMaximo = entorno.maxMemory();
        long heapAsignado = entorno.totalMemory();
        long heapLibre = entorno.freeMemory();
        long heapEnUso = Math.max(0L, heapAsignado - heapLibre);

        imprimirEncabezado("MEMORIA DEL PROCESO JVM");
        imprimirFila("Heap Maximo", heapMaximo, heapMaximo);
        imprimirFila("Heap Asignado", heapAsignado, heapMaximo);
        imprimirFila("Heap En uso", heapEnUso, heapAsignado);
        imprimirFila("Heap Libre (en asignado)", heapLibre, heapAsignado);
    }

    private void imprimirEncabezado(String titulo) {
        System.out.println();
        System.out.println(titulo);
        System.out.printf("%-28s %12s %12s %12s%n", "METRICA", "MB", "GB", "USO (%)");
        System.out.println("--------------------------------------------------------------------");
    }

    private void imprimirFila(String nombre, long bytes, long totalReferencia) {
        double megabytes = bytes / BYTES_POR_MB;
        double gigabytes = bytes / BYTES_POR_GB;
        double porcentaje = totalReferencia > 0 ? (bytes * 100.0) / totalReferencia : 0.0;
        System.out.printf("%-28s %10.2f MB %9.2f GB %9.2f %%%n", nombre, megabytes, gigabytes, porcentaje);
    }
}
