package org.example;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.jupiter.api.AfterAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.openqa.selenium.Alert;
import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import io.github.bonigarcia.wdm.WebDriverManager;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class DemoblazeNegativeTests {

    private static WebDriver driver;
    private static WebDriverWait wait;

    private static final String BASE_URL  = "https://www.demoblaze.com";
    private static final int    TIMEOUT   = 10;

    /** Carpeta donde se guardarán todas las capturas */
    private static final Path SCREENSHOTS_DIR =
            Paths.get(System.getProperty("user.dir"), "screenshots");

    // ─────────────────────────────────────────────────────────────────
    //  CONFIGURACIÓN GLOBAL
    // ─────────────────────────────────────────────────────────────────

    @BeforeAll
    static void configurarDriver() throws IOException {
        // Crear carpeta de capturas si no existe
        Files.createDirectories(SCREENSHOTS_DIR);

        WebDriverManager.chromedriver().setup();

        ChromeOptions opciones = new ChromeOptions();
        opciones.addArguments("--start-maximized");

        driver = new ChromeDriver(opciones);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
        wait = new WebDriverWait(driver, Duration.ofSeconds(TIMEOUT));
    }

    @AfterAll
    static void cerrarDriver() {
        if (driver != null) {
            driver.quit();
        }
        System.out.println("\nCapturas guardadas en: " + SCREENSHOTS_DIR.toAbsolutePath());
    }

    @BeforeEach
    void navegar_a_inicio() {
        driver.get(BASE_URL);
    }

    // ─────────────────────────────────────────────────────────────────
    //  UTILIDAD: tomar captura y guardar con nombre indicado
    // ─────────────────────────────────────────────────────────────────

    /**
     * Toma una captura de pantalla y la guarda en la carpeta screenshots/.
     *
     * @param nombre Nombre del archivo sin extensión, p.ej. "neg01_paso1"
     */
    private void capturarPantalla(String nombre) {
        try {
            File origen = ((TakesScreenshot) driver)
                    .getScreenshotAs(OutputType.FILE);
            Path destino = SCREENSHOTS_DIR.resolve(nombre + ".png");
            Files.copy(origen.toPath(), destino, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("  -> Captura guardada: " + destino.getFileName());
        } catch (IOException e) {
            System.err.println("  [WARN] No se pudo guardar la captura '" + nombre + "': " + e.getMessage());
        }
    }

    // ═════════════════════════════════════════════════════════════════
    //  PRUEBA NEGATIVA 1
    //  Intentar agregar un producto inexistente — Manejo de alertas
    // ═════════════════════════════════════════════════════════════════

    @Test
    @Order(1)
    @DisplayName("[NEG-01] Producto inexistente — Manejo de alertas")
    void productoInexistente_noDebeGenerarAlertaDeExito() {
        driver.get(BASE_URL + "/prod.html?idp_=99999");
        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("body")));

        // Captura 1: página cargada con ID inexistente
        capturarPantalla("neg01_1_pagina_producto_inexistente");

        String nombreProducto = "";
        try {
            WebElement titulo = driver.findElement(By.id("tbodyid"));
            nombreProducto = titulo.getText().trim();
        } catch (NoSuchElementException e) {
            // Esperado
        }

        boolean alertaApareció = false;
        try {
            List<WebElement> botones = driver.findElements(
                    By.xpath("//a[contains(text(),'Add to cart')]"));

            if (!botones.isEmpty()) {
                // Captura 2: botón visible antes del clic
                capturarPantalla("neg01_2_boton_add_visible");
                botones.get(0).click();
                try {
                    Alert alerta = wait.until(ExpectedConditions.alertIsPresent());
                    // Captura 3 (si hubiera alerta — caso de fallo)
                    capturarPantalla("neg01_3_alerta_inesperada");
                    String textoAlerta = alerta.getText();
                    alerta.accept();
                    alertaApareció = textoAlerta != null && !textoAlerta.isEmpty();
                } catch (TimeoutException te) {
                    alertaApareció = false;
                }
            }
        } catch (NoSuchElementException e) {
            alertaApareció = false;
        }

        // Captura final: estado final de la prueba
        capturarPantalla("neg01_4_estado_final");

        assertFalse(alertaApareció,
                "[NEG-01] No debería generarse una alerta de éxito " +
                "para un producto inexistente (ID 99999).");

        System.out.println("[NEG-01] PASS — Producto: '" + nombreProducto
                + "' | Alerta: " + alertaApareció);
    }

    // ═════════════════════════════════════════════════════════════════
    //  PRUEBA NEGATIVA 2
    //  Enviar formulario de contacto vacío — Validación de ausencia
    // ═════════════════════════════════════════════════════════════════

    @Test
    @Order(2)
    @DisplayName("[NEG-02] Formulario de contacto vacío — Validación de ausencia")
    void formularioContactoVacio_debeGenerarAlertaDeError() {
        // Captura 1: página de inicio
        capturarPantalla("neg02_1_inicio");

        WebElement linkContacto = wait.until(
                ExpectedConditions.elementToBeClickable(
                        By.xpath("//a[normalize-space()='Contact']")));
        linkContacto.click();

        WebElement modal = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("exampleModal")));
        assertTrue(modal.isDisplayed(),
                "[NEG-02] El modal de contacto debe estar visible.");

        // Captura 2: modal de contacto abierto y vacío
        capturarPantalla("neg02_2_modal_contacto_vacio");

        WebElement btnEnviar = wait.until(
                ExpectedConditions.elementToBeClickable(
                        By.xpath("//button[normalize-space()='Send message']")));
        btnEnviar.click();

        boolean alertaPresente;
        String textoAlerta = "";
        try {
            Alert alerta = wait.until(ExpectedConditions.alertIsPresent());
            textoAlerta = alerta.getText();
            // Captura 3: alerta activa (antes de aceptarla)
            // Nota: los navegadores modernos bloquean capturas con alerta abierta;
            // se intenta de todas formas y se continúa si falla.
            capturarPantalla("neg02_3_alerta_error_activa");
            alerta.accept();
            alertaPresente = true;
        } catch (TimeoutException e) {
            alertaPresente = false;
        }

        // Captura 4: estado tras cerrar la alerta
        capturarPantalla("neg02_4_tras_cerrar_alerta");

        assertTrue(alertaPresente,
                "[NEG-02] Debe aparecer una alerta al enviar el formulario vacío.");
        assertFalse(textoAlerta.toLowerCase().contains("thanks"),
                "[NEG-02] La alerta NO debe indicar éxito. Texto: '" + textoAlerta + "'");

        System.out.println("[NEG-02] PASS — Texto alerta: '" + textoAlerta + "'");
    }

    // ═════════════════════════════════════════════════════════════════
    //  PRUEBA NEGATIVA 3
    //  Carrito vacío — Verificar comportamiento cuando no hay datos
    // ═════════════════════════════════════════════════════════════════

    @Test
    @Order(3)
    @DisplayName("[NEG-03] Carrito vacío — No debe haber elementos para eliminar")
    void carritoVacio_noDebeContenerProductosNiBotonDelete() throws InterruptedException {
        driver.get(BASE_URL + "/cart.html");

        WebElement tbodyCarrito = wait.until(
                ExpectedConditions.presenceOfElementLocated(By.id("tbodyid")));

        // Esperar carga asíncrona
        Thread.sleep(2500);

        // Captura 1: carrito tras esperar carga asíncrona
        capturarPantalla("neg03_1_carrito_vacio");

        List<WebElement> filasProductos = tbodyCarrito.findElements(By.tagName("tr"));
        List<WebElement> botonesDelete = driver.findElements(
                By.xpath("//a[contains(@onclick,'deleteItem')]"));

        // Captura 2: detalle tabla vacía
        capturarPantalla("neg03_2_tabla_sin_productos");

        assertEquals(0, botonesDelete.size(),
                "[NEG-03] No debe existir ningún botón 'Delete' en carrito vacío. " +
                "Encontrados: " + botonesDelete.size());

        WebElement totalElement = driver.findElement(By.id("totalp"));
        String totalTexto = totalElement.getText().trim();

        // Captura 3: total del carrito
        capturarPantalla("neg03_3_total_carrito");

        assertTrue(totalTexto.isEmpty() || totalTexto.equals("0"),
                "[NEG-03] Total del carrito vacío debe ser '0' o vacío. " +
                "Valor: '" + totalTexto + "'");

        System.out.println("[NEG-03] PASS — Filas: " + filasProductos.size()
                + " | Botones Delete: " + botonesDelete.size()
                + " | Total: '" + totalTexto + "'");
    }

    // ═════════════════════════════════════════════════════════════════
    //  PRUEBA NEGATIVA 4
    //  Sin clic en "Add to cart" — Alerta no debe aparecer
    // ═════════════════════════════════════════════════════════════════

    @Test
    @Order(4)
    @DisplayName("[NEG-04] Sin clic en 'Add to cart' — No debe aparecer alerta")
    void sinHacerClicEnAddToCart_noDebeAparecerAlerta() throws InterruptedException {
        driver.get(BASE_URL + "/prod.html?idp_=1");
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("tbodyid")));

        // Captura 1: página del producto cargada, sin interacción
        capturarPantalla("neg04_1_pagina_producto_sin_accion");

        // Esperar sin ninguna acción
        Thread.sleep(3000);

        // Captura 2: después de esperar 3 segundos sin clic
        capturarPantalla("neg04_2_espera_3s_sin_clic");

        boolean alertaEspontanea = false;
        String textoAlertaEspontanea = "";
        try {
            Alert alerta = new WebDriverWait(driver, Duration.ofSeconds(2))
                    .until(ExpectedConditions.alertIsPresent());
            textoAlertaEspontanea = alerta.getText();
            capturarPantalla("neg04_3_alerta_espontanea_inesperada");
            alerta.accept();
            alertaEspontanea = true;
        } catch (TimeoutException e) {
            alertaEspontanea = false;
        }

        // Captura 3: estado final — sin alerta
        capturarPantalla("neg04_3_estado_final_sin_alerta");

        assertFalse(alertaEspontanea,
                "[NEG-04] NO debe aparecer ninguna alerta sin haber hecho clic. " +
                "Alerta inesperada: '" + textoAlertaEspontanea + "'");

        List<WebElement> btnsAddToCart = driver.findElements(
                By.xpath("//a[contains(text(),'Add to cart')]"));
        assertFalse(btnsAddToCart.isEmpty(),
                "[NEG-04] El botón 'Add to cart' debe existir en la página.");

        System.out.println("[NEG-04] PASS — Alerta espontánea: " + alertaEspontanea
                + " | Botón 'Add to cart' presente: " + !btnsAddToCart.isEmpty());
    }
}
