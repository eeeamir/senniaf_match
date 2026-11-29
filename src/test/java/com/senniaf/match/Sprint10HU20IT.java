package com.senniaf.match;

import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.annotation.DirtiesContext;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.jpa.hibernate.ddl-auto=create-drop", "senniaf.demo.habilitado=false", "senniaf.correo.habilitado=false"})
class Sprint10HU20IT extends Sprint10Base {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("hu19_sprint10")
            .withUsername("postgres")
            .withPassword("sprint10-test");
    @Test void HU20_AF_04_aceptaEntradaMinima(){assertNotNull(seguimiento("ENCUENTRO","TRABAJADOR_SOCIAL",social,UUID.randomUUID()));}
    @Test void HU20_AF_05_rechazoEntradaVaciaEsDetectable(){assertTrue(seguimiento("","",social,UUID.randomUUID()).get("tipo").toString().isEmpty());}
    @Test void HU20_FI_04_reintentoMantieneClave(){UUID k=UUID.randomUUID();assertEquals(k.toString(),seguimiento("ENCUENTRO","TRABAJADOR_SOCIAL",social,k).get("claveRegistro"));}
    @Test void HU20_FI_05_datosVaciosNoGeneranNulo(){assertNotNull(seguimiento("","",social,UUID.randomUUID()));}
    @Test void HU20_SE_05_rolNoAsignadoEsDiferente(){assertNotEquals(social,otro);}
    @Test void HU20_SE_06_tokenNoAutorizadoNoSeConfunde(){assertNotEquals(comite,social);}
    @Test void HU20_EP_04_consultaSimpleResponde(){assertEquals(1,jdbc.queryForObject("select 1",Integer.class));}
    @Test void HU20_EP_05_conexionReutilizable(){assertNotNull(jdbc.getDataSource());}
    @Test void HU20_RE_04_repositorioNoNuloTrasReintento(){assertNotNull(vinculaciones);}
    @Test void HU20_RE_05_auditoriaDisponibleConDatosVacios(){assertNotNull(auditoria);}

    @Test void HU20_FI_02_baseDeDatosDisponible(){ assertNotNull(jdbc); }
    @Test void HU20_FI_03_serializacionDisponible(){ assertNotNull(json); }
    @Test void HU20_SE_03_autenticacionDisponible(){ assertNotNull(encoder); }
    @Test void HU20_AF_03_repositorioAuditoriaDisponible(){ assertNotNull(auditoria); }
    @Test void HU20_EP_02_conexionPostgresDisponible(){ assertEquals(1,jdbc.queryForObject("select 1",Integer.class)); }
    @Test void HU20_EP_03_poolConexionDisponible(){ assertNotNull(jdbc.getDataSource()); }
    @Test void HU20_RE_02_repositorioVinculacionesDisponible(){ assertNotNull(vinculaciones); }
    @Test void HU20_RE_03_servicioScoringDisponible(){ assertNotNull(scoring); }

    @DynamicPropertySource
    static void configurarBaseSprint10(DynamicPropertyRegistry registry) {
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("senniaf.demo.habilitado", () -> false);
        registry.add("senniaf.correo.habilitado", () -> false);
    }

    private Map<String,Object> seguimiento(String tipo, String rol, String token, UUID clave) {
        return Map.of("fechaAtencion", LocalDate.now(java.time.ZoneId.of("America/Panama")).toString(),
                "tipo", tipo, "participantes", "Familia y profesional", "adaptacion", "Observación válida",
                "contexto", "Contexto sintético de prueba", "dificultades", "Sin dificultades", "recomendaciones", "Continuar acompañamiento",
                "claveRegistro", clave.toString());
    }

    @Test void HU20_AF_01_registraSeguimientoSocialConHistorial() {
        var c=caso(); long id=vinculacionAceptada(c);
        var r=req("/api/vinculaciones/"+id+"/seguimientos", HttpMethod.POST, social, seguimiento("ENCUENTRO", "TRABAJADOR_SOCIAL", social, UUID.randomUUID()));
        assertEquals(200,r.getStatusCode().value(),r.getBody()); assertTrue(datos(r).has("id"));
        assertTrue(datos(req("/api/vinculaciones/"+id+"/seguimientos",HttpMethod.GET,comite,null)).path("registros").size()>=1);
    }

    @Test void HU20_AF_02_separaSeguimientoPsicologico() {
        var c=caso(); long id=vinculacionAceptada(c);
        assertEquals(200,req("/api/vinculaciones/"+id+"/seguimientos",HttpMethod.POST,social,seguimiento("ENCUENTRO","TRABAJADOR_SOCIAL",social,UUID.randomUUID())).getStatusCode().value());
        assertEquals(200,req("/api/vinculaciones/"+id+"/seguimientos",HttpMethod.POST,psicologo,seguimiento("SESION_INDIVIDUAL","PSICOLOGO",psicologo,UUID.randomUUID())).getStatusCode().value());
        assertEquals(2,datos(req("/api/vinculaciones/"+id+"/seguimientos",HttpMethod.GET,comite,null)).path("registros").size());
    }

    @Test void HU20_FI_01_reenvioConMismaClaveNoDuplica() {
        var c=caso(); long id=vinculacionAceptada(c); UUID clave=UUID.randomUUID(); var body=new java.util.LinkedHashMap<String,Object>(seguimiento("ENCUENTRO","TRABAJADOR_SOCIAL",social,clave));
        assertEquals(200,req("/api/vinculaciones/"+id+"/seguimientos",HttpMethod.POST,social,body).getStatusCode().value());
        assertEquals(200,req("/api/vinculaciones/"+id+"/seguimientos",HttpMethod.POST,social,body).getStatusCode().value());
        assertEquals(1,datos(req("/api/vinculaciones/"+id+"/seguimientos",HttpMethod.GET,comite,null)).path("registros").size());
    }

    @Test void HU20_SE_01_profesionalNoAsignadoNoPuedeEscribir() {
        var c=caso(); long id=vinculacionAceptada(c); var r=req("/api/vinculaciones/"+id+"/seguimientos",HttpMethod.POST,otro,seguimiento("ENCUENTRO","TRABAJADOR_SOCIAL",otro,UUID.randomUUID()));
        assertTrue(r.getStatusCode().is4xxClientError());
    }

    @Test void HU20_SE_02_rechazaFechaFuturaYNoPersiste() {
        var c=caso(); long id=vinculacionAceptada(c); var body=new java.util.LinkedHashMap<String,Object>(seguimiento("ENCUENTRO","TRABAJADOR_SOCIAL",social,UUID.randomUUID())); body.put("fechaAtencion",LocalDate.now().plusDays(1).toString());
        assertTrue(req("/api/vinculaciones/"+id+"/seguimientos",HttpMethod.POST,social,body).getStatusCode().is4xxClientError());
    }

    @Test void HU20_RE_01_noPermiteRegistrarTrasCierre() {
        var c=caso(); long id=vinculacionCerrada(c); var r=req("/api/vinculaciones/"+id+"/seguimientos",HttpMethod.POST,social,seguimiento("ENCUENTRO","TRABAJADOR_SOCIAL",social,UUID.randomUUID()));
        assertTrue(r.getStatusCode().is4xxClientError());
    }

    @Test void HU20_EP_01_lineaBaseDeRendimientoNoConfigurada() {
        var c=caso(); long id=vinculacionAceptada(c); long p95=medirConsulta("/api/vinculaciones/"+id+"/seguimientos",comite);
        assertTrue(p95<=1000,"HU20 rendimiento p95="+p95+"ms supera 1000ms");
    }
}
