package org.example;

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

    /** URL base del sitio bajo prueba */
    private static final String BASE_URL = "https://www.demoblaze.com";

    /** Tiempo de espera máximo para condiciones explícitas (segundos) */
    private static final int TIMEOUT = 10;

    // ─────────────────────────────────────────────────────────────────
    //  CONFIGURACIÓN GLOBAL
    // ─────────────────────────────────────────────────────────────────

    @BeforeAll
    static void configurarDriver() {
        // WebDriverManager descarga y configura ChromeDriver automáticamente
        WebDriverManager.chromedriver().setup();

        ChromeOptions opciones = new ChromeOptions();
        // Navegador visible (modo con ventana)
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
    }

    @BeforeEach
    void navegar_a_inicio() {
        driver.get(BASE_URL);
    }

    // ═════════════════════════════════════════════════════════════════
    //  PRUEBA NEGATIVA 1
    //  Intentar agregar un producto inexistente — Manejo de alertas
    // ═════════════════════════════════════════════════════════════════

    /**
     * Objetivo: Verificar que al navegar directamente a la URL de un
     * producto que no existe, el sistema no lanza una alerta ni muestra
     * información de producto válida; en cambio, la página se carga sin
     * datos útiles (nombre de producto vacío o alertas de JS capturadas).
     *
     * Comportamiento esperado: NO debe aparecer ninguna alerta de
     * "Add to cart" exitoso porque el producto no existe.
     */
    @Test
    @Order(1)
    @DisplayName("[NEG-01] Producto inexistente — Manejo de alertas")
    void productoInexistente_noDebeGenerarAlertaDeExito() {
        // Navegar a un prod.html con un ID inexistente
        driver.get(BASE_URL + "/prod.html?idp_=99999");

        // Esperar a que la página cargue la estructura básica
        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("body")));

        // Intentar localizar el nombre del producto
        String nombreProducto = "";
        try {
            WebElement titulo = driver.findElement(By.id("tbodyid"));
            nombreProducto = titulo.getText().trim();
        } catch (NoSuchElementException e) {
            // Esperado: el contenedor puede estar vacío
        }

        // Intentar hacer clic en "Add to cart" si apareciera el botón
        boolean alertaApareció = false;
        try {
            List<WebElement> botones = driver.findElements(
                    By.xpath("//a[contains(text(),'Add to cart')]"));

            if (!botones.isEmpty()) {
                botones.get(0).click();
                // Esperar brevemente por una posible alerta
                try {
                    Alert alerta = wait.until(
                            ExpectedConditions.alertIsPresent());
                    String textoAlerta = alerta.getText();
                    alerta.accept();
                    // Si aparece alerta de confirmación con datos del producto
                    // inexistente, el test falla
                    alertaApareció = textoAlerta != null
                            && !textoAlerta.isEmpty();
                } catch (TimeoutException te) {
                    // Correcto: no hubo alerta
                    alertaApareció = false;
                }
            }
        } catch (NoSuchElementException e) {
            // Correctísimo: no hay botón de compra para producto inexistente
            alertaApareció = false;
        }

        assertFalse(alertaApareció,
                "[NEG-01] No debería generarse una alerta de éxito " +
                "para un producto inexistente (ID 99999).");

        System.out.println("[NEG-01] PASS — Nombre del producto recuperado: '"
                + nombreProducto + "' | Alerta generada: " + alertaApareció);
    }

    // ═════════════════════════════════════════════════════════════════
    //  PRUEBA NEGATIVA 2
    //  Enviar formulario de contacto vacío — Validación de ausencia
    // ═════════════════════════════════════════════════════════════════

    /**
     * Objetivo: Verificar que al abrir el modal de contacto y presionar
     * "Send message" sin completar ningún campo, el sistema muestra una
     * alerta de error o no procesa el envío.
     *
     * Comportamiento esperado: aparece una alerta con mensaje de error
     * indicando que los campos son obligatorios.
     */
    @Test
    @Order(2)
    @DisplayName("[NEG-02] Formulario de contacto vacío — Validación de ausencia")
    void formularioContactoVacio_debeGenerarAlertaDeError() {
        // Abrir el menú de contacto
        WebElement linkContacto = wait.until(
                ExpectedConditions.elementToBeClickable(
                        By.xpath("//a[normalize-space()='Contact']")));
        linkContacto.click();

        // Esperar a que el modal de contacto sea visible
        WebElement modal = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("exampleModal")));
        assertTrue(modal.isDisplayed(),
                "[NEG-02] El modal de contacto debe estar visible.");

        // *** NO se rellena ningún campo ***

        // Intentar hacer clic en "Send message" directamente
        WebElement btnEnviar = wait.until(
                ExpectedConditions.elementToBeClickable(
                        By.xpath("//button[normalize-space()='Send message']")));
        btnEnviar.click();

        // Capturar la alerta esperada
        boolean alertaPresente;
        String textoAlerta = "";
        try {
            Alert alerta = wait.until(
                    ExpectedConditions.alertIsPresent());
            textoAlerta = alerta.getText();
            alerta.accept();
            alertaPresente = true;
        } catch (TimeoutException e) {
            alertaPresente = false;
        }

        assertTrue(alertaPresente,
                "[NEG-02] Debe aparecer una alerta de error al enviar " +
                "el formulario de contacto completamente vacío.");

        assertFalse(textoAlerta.toLowerCase().contains("thanks"),
                "[NEG-02] La alerta NO debe indicar éxito cuando el " +
                "formulario está vacío. Texto recibido: '" + textoAlerta + "'");

        System.out.println("[NEG-02] PASS — Texto de alerta: '" + textoAlerta + "'");
    }

    // ═════════════════════════════════════════════════════════════════
    //  PRUEBA NEGATIVA 3
    //  Intentar eliminar producto que no está en carrito
    //  Verificar comportamiento cuando no hay datos
    // ═════════════════════════════════════════════════════════════════

    /**
     * Objetivo: Navegar al carrito de compras sin haber agregado ningún
     * producto y verificar que la tabla de ítems está vacía; no deben
     * existir botones "Delete" y el total debe ser 0.
     *
     * Comportamiento esperado: la tabla de productos del carrito no
     * contiene filas con datos ni botones de eliminación.
     */
    @Test
    @Order(3)
    @DisplayName("[NEG-03] Carrito vacío — No debe haber elementos para eliminar")
    void carritoVacio_noDebeContenerProductosNiBotonDelete() {
        // Navegar directamente a la página del carrito
        driver.get(BASE_URL + "/cart.html");

        // Esperar a que el cuerpo de la tabla se cargue
        WebElement tbodyCarrito = wait.until(
                ExpectedConditions.presenceOfElementLocated(
                        By.id("tbodyid")));

        // Esperar un momento adicional por si hay carga asíncrona de items
        try {
            Thread.sleep(2500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Obtener las filas con productos
        List<WebElement> filasProductos = tbodyCarrito.findElements(
                By.tagName("tr"));

        // Verificar que no hay botones "Delete" en el carrito vacío
        List<WebElement> botonesDelete = driver.findElements(
                By.xpath("//a[contains(@onclick,'deleteItem')]"));

        assertEquals(0, botonesDelete.size(),
                "[NEG-03] No debe existir ningún botón 'Delete' en un " +
                "carrito vacío. Botones encontrados: " + botonesDelete.size());

        // Verificar que el total es 0 o está vacío
        WebElement totalElement = driver.findElement(By.id("totalp"));
        String totalTexto = totalElement.getText().trim();
        assertTrue(totalTexto.isEmpty() || totalTexto.equals("0"),
                "[NEG-03] El total del carrito vacío debe ser '0' o estar " +
                "vacío. Valor encontrado: '" + totalTexto + "'");

        System.out.println("[NEG-03] PASS — Filas en carrito: " + filasProductos.size()
                + " | Botones Delete: " + botonesDelete.size()
                + " | Total: '" + totalTexto + "'");
    }

    // ═════════════════════════════════════════════════════════════════
    //  PRUEBA NEGATIVA 4
    //  Confirmar que alerta NO aparece sin haber hecho clic en
    //  "Add to cart" — Captura de alerta sin acción previa
    // ═════════════════════════════════════════════════════════════════

    /**
     * Objetivo: Abrir la página de un producto existente sin realizar
     * ninguna acción y comprobar que NO se genera ninguna alerta de
     * JavaScript espontáneamente.
     *
     * Comportamiento esperado: no debe haber ninguna alerta activa al
     * cargar la página del producto sin interacción del usuario.
     */
    @Test
    @Order(4)
    @DisplayName("[NEG-04] Sin clic en 'Add to cart' — No debe aparecer alerta")
    void sinHacerClicEnAddToCart_noDebeAparecerAlerta() throws InterruptedException {
        // Navegar a la página de un producto real existente (Samsung Galaxy S6)
        driver.get(BASE_URL + "/prod.html?idp_=1");

        // Esperar a que la página cargue completamente
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("tbodyid")));

        // Esperar algunos segundos sin realizar ninguna acción
        Thread.sleep(3000);

        // Intentar capturar una alerta sin haber hecho ningún clic
        boolean alertaEspontanea = false;
        String textoAlertaEspontanea = "";
        try {
            Alert alerta = new WebDriverWait(driver, Duration.ofSeconds(2))
                    .until(ExpectedConditions.alertIsPresent());
            textoAlertaEspontanea = alerta.getText();
            alerta.accept();
            alertaEspontanea = true;
        } catch (TimeoutException e) {
            // Correcto: no hay alerta espontánea
            alertaEspontanea = false;
        }

        assertFalse(alertaEspontanea,
                "[NEG-04] NO debe aparecer ninguna alerta sin haber " +
                "hecho clic en 'Add to cart'. Alerta inesperada: '"
                + textoAlertaEspontanea + "'");

        // Validación adicional: verificar que el botón Add to cart existe
        // pero que NO se ha activado automáticamente
        List<WebElement> btnsAddToCart = driver.findElements(
                By.xpath("//a[contains(text(),'Add to cart')]"));
        assertFalse(btnsAddToCart.isEmpty(),
                "[NEG-04] El botón 'Add to cart' debe existir en la " +
                "página del producto para que la prueba sea válida.");

        System.out.println("[NEG-04] PASS — Alerta espontánea detectada: "
                + alertaEspontanea
                + " | Botón 'Add to cart' presente: " + !btnsAddToCart.isEmpty());
    }
}
