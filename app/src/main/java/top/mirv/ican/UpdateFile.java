package top.mirv.ican;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;
public final class UpdateFile extends ContentProvider {
    @Override public boolean onCreate(){return true;}
    File file(Uri u){if(!"/update.apk".equals(u.getPath()))throw new IllegalArgumentException();return new File(getContext().getCacheDir(),"update.apk");}
    @Override public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{if(!"r".equals(mode))throw new SecurityException();return ParcelFileDescriptor.open(file(u),ParcelFileDescriptor.MODE_READ_ONLY);}
    @Override public String getType(Uri u){return "application/vnd.android.package-archive";}
    @Override public Cursor query(Uri u,String[] projection,String selection,String[] args,String sort){String[] columns=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;MatrixCursor c=new MatrixCursor(columns);Object[] row=new Object[columns.length];for(int i=0;i<columns.length;i++)row[i]=OpenableColumns.DISPLAY_NAME.equals(columns[i])?"iCan-update.apk":OpenableColumns.SIZE.equals(columns[i])?file(u).length():null;c.addRow(row);return c;}
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
