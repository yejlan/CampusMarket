package edu.campus.market.service;
import edu.campus.market.web.Problem;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.*;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Service;
@Service
public class Captchas {
    public record Challenge(String id,String image){}
    private record Answer(String code,long expires){}
    private final Map<String,Answer> cache=new HashMap<>();
    private final SecureRandom random=new SecureRandom();
    private final Clock clock;
    public Captchas(Clock clock){this.clock=clock;}
    public Challenge create(){
        String alphabet="23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
        StringBuilder code=new StringBuilder();for(int index=0;index<5;index++)code.append(alphabet.charAt(random.nextInt(alphabet.length())));
        String id=UUID.randomUUID().toString();
        synchronized(cache){cache.values().removeIf(answer->answer.expires<=clock.millis());Problem.require(cache.size()<4096,429,"验证码请求过多");cache.put(id,new Answer(code.toString(),clock.millis()+180000));}
        var image=new BufferedImage(160,54,BufferedImage.TYPE_INT_RGB);var pen=image.createGraphics();
        pen.setColor(new Color(235,244,229));pen.fillRect(0,0,160,54);pen.setFont(new Font("SansSerif",Font.BOLD,31));
        for(int index=0;index<18;index++){pen.setColor(new Color(120+random.nextInt(100),145+random.nextInt(80),140+random.nextInt(90)));pen.drawLine(random.nextInt(160),random.nextInt(54),random.nextInt(160),random.nextInt(54));}
        for(int index=0;index<5;index++){pen.setColor(new Color(12,65+random.nextInt(65),53));pen.drawString(code.substring(index,index+1),11+index*29,34+random.nextInt(12));}pen.dispose();
        var bytes=new ByteArrayOutputStream();try{ImageIO.write(image,"png",bytes);}catch(IOException ex){throw new IllegalStateException(ex);}
        return new Challenge(id,"data:image/png;base64,"+Base64.getEncoder().encodeToString(bytes.toByteArray()));
    }
    public void verify(String id,String code){
        Answer answer;synchronized(cache){answer=cache.remove(id);}
        Problem.require(answer!=null&&answer.expires>clock.millis()&&answer.code.equalsIgnoreCase(code.trim()),400,"验证码错误或已失效，请刷新");
    }
}
