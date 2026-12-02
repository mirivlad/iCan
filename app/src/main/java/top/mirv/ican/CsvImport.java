package top.mirv.ican;
import java.io.*;
import java.time.*;
import java.util.*;
final class CsvImport {
    static List<List<String>> parse(Reader reader)throws IOException{
        PushbackReader r=new PushbackReader(reader,1);List<List<String>> rows=new ArrayList<>();List<String> row=new ArrayList<>();StringBuilder field=new StringBuilder();boolean quoted=false;int ch;long size=0;
        while((ch=r.read())!=-1){if(++size>16000000)throw new IOException("File too large");if(quoted){if(ch=='"'){int n=r.read();if(n=='"')field.append('"');else{quoted=false;if(n!=-1)r.unread(n);}}else field.append((char)ch);}
            else if(ch=='"'&&field.length()==0)quoted=true;
            else if(ch==','){row.add(field.toString());field.setLength(0);}
            else if(ch=='\r'||ch=='\n'){if(ch=='\r'){int n=r.read();if(n!=-1&&n!='\n')r.unread(n);}row.add(field.toString());field.setLength(0);rows.add(row);row=new ArrayList<>();}
            else field.append((char)ch);
        }
        if(quoted)throw new IOException("Unclosed quote");if(field.length()>0||!row.isEmpty()){row.add(field.toString());rows.add(row);}return rows;
    }
    static Double number(String s){if(s.isEmpty())return null;double x=Double.parseDouble(s);if(!Double.isFinite(x))throw new IllegalArgumentException();return x;}
    static List<Store.Event> events(Reader r)throws IOException{
        List<List<String>> rows=parse(r);if(rows.isEmpty()||!rows.get(0).equals(Arrays.asList("id","time_utc","kind","a","b","c","note")))throw new IOException("Invalid CSV header");List<Store.Event> result=new ArrayList<>();
        for(int i=1;i<rows.size();i++){List<String> a=rows.get(i);if(a.size()!=7||!Arrays.asList("smoke","coffee","bp","med","sleep","well","migraine","pulse","glucose","weight","water","food").contains(a.get(2)))throw new IOException("Invalid event");result.add(new Store.Event(Long.parseLong(a.get(0)),Instant.parse(a.get(1)).toEpochMilli(),a.get(2),number(a.get(3)),number(a.get(4)),number(a.get(5)),a.get(6)));}
        return result;
    }
}
