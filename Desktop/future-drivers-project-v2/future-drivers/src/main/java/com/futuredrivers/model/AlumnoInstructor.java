
package com.futuredrivers.model;

import java.io.Serializable;

public class AlumnoInstructor implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long idAlumno;
    private String dni;
    private String nombres;
    private String apellidos;
    private String telefono;
    private String email;
    private String categoriaLicencia;
    private String nombrePaquete;
    private String estadoMatricula;
    private int totalClases;
    private int clasesCompletadas;

    public AlumnoInstructor() {
    }

    public Long getIdAlumno() {
        return idAlumno;
    }

    public void setIdAlumno(Long idAlumno) {
        this.idAlumno = idAlumno;
    }

    public String getDni() {
        return dni;
    }

    public void setDni(String dni) {
        this.dni = dni;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getNombreCompleto() {
        String nombre = nombres == null ? "" : nombres;
        String apellido = apellidos == null ? "" : apellidos;
        return (nombre + " " + apellido).trim();
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCategoriaLicencia() {
        return categoriaLicencia;
    }

    public void setCategoriaLicencia(String categoriaLicencia) {
        this.categoriaLicencia = categoriaLicencia;
    }

    public String getNombrePaquete() {
        return nombrePaquete;
    }

    public void setNombrePaquete(String nombrePaquete) {
        this.nombrePaquete = nombrePaquete;
    }

    public String getEstadoMatricula() {
        return estadoMatricula;
    }

    public void setEstadoMatricula(String estadoMatricula) {
        this.estadoMatricula = estadoMatricula;
    }

    public int getTotalClases() {
        return totalClases;
    }

    public void setTotalClases(int totalClases) {
        this.totalClases = totalClases;
    }

    public int getClasesCompletadas() {
        return clasesCompletadas;
    }

    public void setClasesCompletadas(int clasesCompletadas) {
        this.clasesCompletadas = clasesCompletadas;
    }
}
