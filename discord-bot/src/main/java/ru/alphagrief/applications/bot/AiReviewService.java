package ru.alphagrief.applications.bot;
import java.net.URI;import java.net.http.*;import java.time.Duration;
public final class AiReviewService {
 private final String endpoint,key,model;private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
 public AiReviewService(String endpoint,String key,String model){this.endpoint=endpoint;this.key=key;this.model=model;}
 public String review(String kind,String answers){if(key==null||key.isBlank()||endpoint==null||endpoint.isBlank())return "ИИ-анализ не настроен. Нужна ручная проверка.";
 String prompt="Проанализируй заявку на роль "+kind+". Дай краткое резюме, сильные стороны, риски и вопросы. Не принимай решение за администратора. Ответы: "+answers;
 String body="{\"model\":"+q(model)+",\"messages\":[{\"role\":\"system\",\"content\":\"Ты помощник модератора. Не выдумывай факты; решение всегда принимает человек.\"},{\"role\":\"user\",\"content\":"+q(prompt)+"}]}";
 try{HttpRequest req=HttpRequest.newBuilder(URI.create(endpoint)).timeout(Duration.ofSeconds(35)).header("Authorization","Bearer "+key).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();HttpResponse<String> res=http.send(req,HttpResponse.BodyHandlers.ofString());if(res.statusCode()<200||res.statusCode()>=300)return "ИИ недоступен: HTTP "+res.statusCode()+". Проверь вручную.";return res.body();}catch(Exception e){return "ИИ-анализ не выполнен ("+e.getClass().getSimpleName()+"). Проверь вручную.";}}
 private static String q(String s){if(s==null)s="";return "\""+s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r")+"\"";}
}