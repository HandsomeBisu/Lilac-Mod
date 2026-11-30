package dev.lilac.core;
import java.nio.file.*;
import java.io.*;
import java.util.*;
/** Named HUD snapshots. Opaque file IDs keep user names out of filesystem paths. */
public final class HudPresets {
 private final Path directory;
 public HudPresets(Path directory){this.directory=directory;}
 public Map<String,String> list()throws IOException{Map<String,String> result=new TreeMap<>();if(!Files.exists(directory))return result;try(java.util.stream.Stream<Path> files=Files.list(directory)){for(Path p:(Iterable<Path>)files.filter(p->p.getFileName().toString().matches("[0-9a-f-]{36}\\.properties"))::iterator){try{Properties v=read(p);result.put(p.getFileName().toString().replace(".properties",""),v.getProperty("name","Preset"));}catch(IllegalArgumentException ignored){}}}return result;}
 private Path path(String id){if(!id.matches("[0-9a-f-]{36}"))throw new IllegalArgumentException("Invalid preset ID");return directory.resolve(id+".properties");}
 private static Properties read(Path p)throws IOException{Properties v=new Properties();try(Reader r=Files.newBufferedReader(p)){v.load(r);}if(!"1".equals(v.getProperty("presetSchema")))throw new IllegalArgumentException("Invalid preset schema");return v;}
 private void write(String id,Properties v)throws IOException{Files.createDirectories(directory);Path temp=Files.createTempFile(directory,"preset-",".tmp");try{try(Writer w=Files.newBufferedWriter(temp)){v.store(w,"Lilac HUD preset");}try{Files.move(temp,path(id),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(temp,path(id),StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(temp);}}
 private static String name(String name){String n=name.trim();if(n.isEmpty()||n.length()>64)throw new IllegalArgumentException("Preset name must have 1–64 characters");return n;}
 public String save(String name,ClientConfig config)throws IOException{Properties v=new Properties();v.setProperty("presetSchema","1");v.setProperty("name",name(name));for(HudModule m:HudModule.values())if(m.rendersHud())config.storedHud(m).store(v,m);String id=UUID.randomUUID().toString();write(id,v);return id;}
 public void rename(String id,String name)throws IOException{Properties v=read(path(id));v.setProperty("name",name(name));write(id,v);}
 public String copy(String id,String name)throws IOException{Properties v=read(path(id));v.setProperty("name",name(name));String next=UUID.randomUUID().toString();write(next,v);return next;}
 public void delete(String id)throws IOException{Files.delete(path(id));}
 public void apply(String id,ClientConfig config)throws IOException{Properties v=read(path(id));Map<HudModule,HudSettings> snapshot=new EnumMap<>(HudModule.class);for(HudModule m:HudModule.values())if(m.rendersHud())snapshot.put(m,HudSettings.load(v,m));config.applyHudSnapshot(snapshot);}
}
