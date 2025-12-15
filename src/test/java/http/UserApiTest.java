package http;

// ==============================================
// ЧАСТЬ 5: ПРИМЕР ТЕСТА API С PLAYWRIGHT
// ==============================================

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class UserApiTest {

    // Playwright объекты для работы с API
    private Playwright playwright;
    private APIRequestContext request;

    @BeforeAll
    public void setup() {
        // Инициализируем Playwright и создаём контекст для API запросов
        playwright = Playwright.create();
        request = playwright.request().newContext(new APIRequest.NewContextOptions()
                .setBaseURL("https://api.example.com")  // Базовый URL API
                .setExtraHTTPHeaders(Map.of(
                        "Accept", "application/json"  // Всегда ждём JSON в ответ
                ))
        );
    }

    @AfterAll
    public void tearDown() {
        // Закрываем ресурсы после всех тестов
        if (request != null) request.dispose();
        if (playwright != null) playwright.close();
    }

    // ТЕСТ: Полный жизненный цикл пользователя через API с Playwright
    @Test
    public void testUserLifecycle() {

        // 1. СОЗДАНИЕ ПОЛЬЗОВАТЕЛЯ (POST) =================================
        String userData = "{\"name\": \"Anna\", \"email\": \"anna@test.com\"}";

        // Отправляем POST запрос с JSON данными
        APIResponse createResponse = request.post("/api/users",
                RequestOptions.create()
                        .setHeader("Content-Type", "application/json")  // ЗАГОЛОВОК: Формат отправляемых данных
                        .setData(userData)                               // ТЕЛО ЗАПРОСА: JSON строка
        );

        // ПРОВЕРКА ОТВЕТА НА СОЗДАНИЕ:
        assertEquals(201, createResponse.status());                     // СТАТУС-КОД: Ожидаем 201 Created
        assertEquals("application/json",
                createResponse.headers().get("content-type"));      // ЗАГОЛОВОК: Проверяем формат ответа (JSON)

        // Извлекаем ID созданного пользователя из тела ответа (предполагаем JSON ответ)
        String responseBody = createResponse.text();
        // В реальном тесте здесь был бы парсинг JSON, для примера используем упрощённый вариант
        String userId = "123"; // В реальности: extractIdFromJson(responseBody)

        // 2. ПОЛУЧЕНИЕ СОЗДАННОГО ПОЛЬЗОВАТЕЛЯ (GET) ======================
        APIResponse getResponse = request.get("/api/users/" + userId);  // МЕТОД: GET + URL с ID

        assertEquals(200, getResponse.status());                        // СТАТУС-КОД: Ожидаем 200 OK
        assertTrue(getResponse.text().contains("Anna"));                // Проверяем, что в ответе есть имя

        // 3. ЧАСТИЧНОЕ ОБНОВЛЕНИЕ (PATCH) =================================
        String updateData = "{\"email\": \"anna_updated@test.com\"}";

        APIResponse updateResponse = request.patch("/api/users/" + userId,
                RequestOptions.create()
                        .setHeader("Content-Type", "application/json")
                        .setData(updateData)
        );

        assertEquals(200, updateResponse.status());                     // СТАТУС-КОД: 200 OK

        // 4. УДАЛЕНИЕ (DELETE) ============================================
        APIResponse deleteResponse = request.delete("/api/users/" + userId);  // МЕТОД: DELETE

        assertEquals(204, deleteResponse.status());                     // СТАТУС-КОД: 204 No Content
        assertNull(deleteResponse.text());                              // Тело ответа должно быть пустым

        // 5. ПРОВЕРКА, ЧТО ПОЛЬЗОВАТЕЛЬ УДАЛЁН (GET -> 404) ===============
        APIResponse checkResponse = request.get("/api/users/" + userId);

        assertEquals(404, checkResponse.status());                      // СТАТУС-КОД: 404 Not Found

        // ИТОГ: В одном тесте мы использовали 4 метода HTTP (POST, GET, PATCH, DELETE)
        // и проверили 5 разных статус-кодов (201, 200, 200, 204, 404) с помощью Playwright
    }

    // Пример более сложного теста с проверкой заголовков
    @Test
    public void testResponseHeadersAndStatus() {
        // Тест на получение списка пользователей
        APIResponse response = request.get("/api/users");

        // Проверяем статус-код
        assertEquals(200, response.status());                           // Успешный ответ

        // Проверяем важные заголовки
        Map<String, String> headers = response.headers();
        assertTrue(headers.containsKey("content-type"));                // Заголовок Content-Type должен быть
        assertEquals("application/json", headers.get("content-type"));  // Формат - JSON

        assertTrue(headers.containsKey("date"));                        // Заголовок с датой должен присутствовать

        // Проверяем, что тело ответа не пустое и это валидный JSON
        String body = response.text();
        assertNotNull(body);
        assertTrue(body.length() > 0);
    }

    // Пример негативного теста: попытка создать пользователя без обязательного поля
    @Test
    public void testBadRequest() {
        // Отправляем неполные данные (без email)
        String invalidUserData = "{\"name\": \"John\"}";

        APIResponse response = request.post("/api/users",
                RequestOptions.create()
                        .setHeader("Content-Type", "application/json")
                        .setData(invalidUserData)
        );

        // Ожидаем ошибку клиента 400 Bad Request
        assertEquals(400, response.status());                           // СТАТУС-КОД: 400 Bad Request

        // Можно проверить тело ответа на наличие сообщения об ошибке
        String errorBody = response.text();
        assertTrue(errorBody.contains("error") || errorBody.contains("validation"));
    }
}