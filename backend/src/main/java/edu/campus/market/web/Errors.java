package edu.campus.market.web;
import org.slf4j.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.NoHandlerFoundException;
@RestControllerAdvice
public class Errors {
    private static final Logger LOG=LoggerFactory.getLogger(Errors.class);
    private ResponseEntity<Api<Void>> error(int status,String text){return ResponseEntity.status(status).body(new Api<>(false,null,text));}
    @ExceptionHandler(Problem.class) ResponseEntity<?> problem(Problem ex){return error(ex.status,ex.getMessage());}
    @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<?> invalid(MethodArgumentNotValidException ex){
        var field=ex.getBindingResult().getFieldError(); return error(400,field==null?"参数不合法":field.getField()+"："+field.getDefaultMessage());
    }
    @ExceptionHandler({HttpMessageNotReadableException.class,MissingServletRequestParameterException.class,MissingServletRequestPartException.class,MethodArgumentTypeMismatchException.class})
    ResponseEntity<?> malformed(){return error(400,"请求参数缺失或格式错误");}
    @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<?> conflict(){return error(409,"记录重复或违反数据约束");}
    @ExceptionHandler(MaxUploadSizeExceededException.class) ResponseEntity<?> large(){return error(413,"图片文件超过大小限制");}
    @ExceptionHandler(NoHandlerFoundException.class) ResponseEntity<?> missing(){return error(404,"接口不存在");}
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class) ResponseEntity<?> method(){return error(405,"接口不支持该请求方法");}
    @ExceptionHandler(Exception.class) ResponseEntity<?> unknown(Exception ex){LOG.error("Unhandled request failure",ex);return error(500,"服务器处理失败");}
}
