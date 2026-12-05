package edu.campus.market.web;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.*;
public record Api<T>(boolean success, T data, String message) {
    public static <T> Api<T> ok(T data) { return new Api<>(true,data,null); }
    public static <T> ResponseEntity<Api<T>> created(T data) { return ResponseEntity.status(201).body(ok(data)); }
    public static Map<String,Object> fields(Object... pairs) {
        Map<String,Object> result=new LinkedHashMap<>();
        for(int index=0; index<pairs.length; index+=2) result.put((String)pairs[index],pairs[index+1]);
        return result;
    }
}
