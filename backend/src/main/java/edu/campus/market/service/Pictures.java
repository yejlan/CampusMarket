package edu.campus.market.service;
import edu.campus.market.mapper.MediaMapper;
import edu.campus.market.entity.Entities.Media;
import edu.campus.market.web.Problem;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import static edu.campus.market.web.Problem.*;
@Service
public class Pictures {
    private final Path root;
    private final MediaMapper media;
    public Pictures(@Value("${market.uploads}") String root, MediaMapper media){this.root=Path.of(root).toAbsolutePath();this.media=media;}
    public String write(MultipartFile file,boolean privateFile){
        require(file!=null&&!file.isEmpty(),400,"请选择图片");
        try(var stream=ImageIO.createImageInputStream(file.getInputStream())){
            require(stream!=null,400,"无法读取图片");
            var readers=ImageIO.getImageReaders(stream);
            require(readers.hasNext(),400,"仅支持 PNG/JPEG 图片");
            var reader=readers.next();
            try {
                require(java.util.Set.of("png","jpeg").contains(reader.getFormatName().toLowerCase(java.util.Locale.ROOT)),400,"仅支持 PNG/JPEG 图片");
                reader.setInput(stream,true,true);
                require((long)reader.getWidth(0)*reader.getHeight(0)<=12000000,400,"图片像素过大");
                var image=reader.read(0);
                var clean=new BufferedImage(image.getWidth(),image.getHeight(),BufferedImage.TYPE_INT_RGB);
                var graphics=clean.createGraphics();graphics.setColor(Color.WHITE);graphics.fillRect(0,0,clean.getWidth(),clean.getHeight());graphics.drawImage(image,0,0,null);graphics.dispose();
                var key=UUID.randomUUID().toString();
                var target=file(key,privateFile);Files.createDirectories(target.getParent());ImageIO.write(clean,"jpeg",target.toFile());return key;
            } finally { reader.dispose(); }
        } catch(IOException ex){throw new Problem(400,"图片无法处理");}
    }
    public String publish(long owner,MultipartFile file){
        Media entry=new Media();entry.id=write(file,false);entry.ownerId=owner;
        try{media.insert(entry);}catch(RuntimeException ex){delete(entry.id,false);throw ex;}
        return "/api/images/"+entry.id;
    }
    public void owned(long owner,String url){
        require(url!=null&&url.matches("/api/images/[a-f0-9-]{36}"),400,"请上传图片");
        Media entry=media.selectById(url.substring(12));require(entry!=null&&entry.ownerId==owner,403,"不能使用他人上传的图片");
    }
    public Path file(String key,boolean privateFile){require(key!=null&&key.matches("[a-f0-9-]{36}"),404,"图片不存在");return root.resolve(privateFile?"private":"public").resolve(key+".jpg");}
    public void delete(String key,boolean privateFile){if(key!=null)try{Files.deleteIfExists(file(key,privateFile));}catch(IOException ignored){}}
    public Path read(String key,boolean privateFile){var file=file(key,privateFile);require(Files.isRegularFile(file),404,"图片不存在");return file;}
}
