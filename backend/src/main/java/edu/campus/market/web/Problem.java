package edu.campus.market.web;
public class Problem extends RuntimeException {
    public final int status;
    public Problem(int status,String message){super(message);this.status=status;}
    public static void require(boolean condition,int status,String message){if(!condition) throw new Problem(status,message);}
    public static <T> T found(T value){require(value!=null,404,"记录不存在");return value;}
}
