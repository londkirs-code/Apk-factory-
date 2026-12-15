package il.co.londkirs.archive;

import java.util.*;
import java.util.regex.*;

/** Only allow-listed system error identifiers and code locations. No file names, URIs or records. */
final class Trace {
    static final Pattern ERRNO=Pattern.compile("\\b(EIO|ENOSPC|EACCES|EPERM|ENODEV|ENXIO|EINVAL|EBADF|ENOENT|EPIPE|ESPIPE|ENOTCONN|EAGAIN|ETIMEDOUT|EINTR|EFAULT|EROFS|EMFILE|ENOMEM|ENOTDIR|EISDIR|EOVERFLOW|EFBIG|ENOTSUP|ESTALE|ENODATA|ECANCELED|ECONNRESET)\\b");
    static String reason(Throwable e){
        StringBuilder b=new StringBuilder();
        for(int i=0;i<6&&e!=null;i++,e=e.getCause()){
            if(i!=0)b.append(" ← ");
            b.append(e.getClass().getSimpleName());
            String msg=String.valueOf(e.getMessage());
            Matcher m=ERRNO.matcher(msg);
            if(m.find())b.append(" ").append(m.group());
            else{
                String lower=msg.toLowerCase(Locale.ROOT);
                for(String marker:new String[]{"input/output error","permission denied","no space left","empty input",
                        "short input","stream closed","closed stream","no progress","broken pipe","resetting to invalid mark",
                        "zero bytes","timed out","invalid argument","bad file descriptor","unexpected end","count mismatch","unexpected type"})
                    if(lower.contains(marker)){b.append(" ").append(marker);break;}
            }
        }
        return b.toString();
    }
    static String describe(ImportSource s,String kind,Throwable failure){
        StringBuilder b=new StringBuilder();
        b.append(kind).append(" · ").append(s.phase).append(" · ניסיון ").append(s.attempt)
            .append("\nבתים שהועתקו ").append(s.bytes);
        if(s.expected>0)b.append(" מתוך ").append(s.expected);
        b.append("\nרשומות שנקראו ").append(s.rows);
        if(s.firstFailure!=null){
            b.append("\nניסיון ראשון ").append(s.firstPhase).append(" · ").append(s.firstBytes)
                .append(" · ").append(reason(s.firstFailure));
            if(s.firstBytes>0&&s.firstBytes==s.bytes&&failure!=null&&s.phase==ImportSource.Phase.READ)
                b.append("\nהקריאה נעצרה שוב באותו מיקום.");
        }
        if(failure!=null){
            b.append("\n").append(reason(failure));
            int shown=0;
            for(StackTraceElement f:failure.getStackTrace()){
                if(shown>=2&&!f.getClassName().startsWith("il.co.londkirs.archive."))continue;
                String cls=f.getClassName();
                b.append("\n").append(cls.substring(cls.lastIndexOf('.')+1)).append('.').append(f.getMethodName()).append(':').append(f.getLineNumber());
                if(++shown>=4)break;
            }
        }
        return b.toString();
    }
}
