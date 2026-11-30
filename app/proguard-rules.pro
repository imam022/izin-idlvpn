-repackageclasses ''
-allowaccessmodification

##Obfuscate Dictioonary
-obfuscationdictionary dictionary.txt
-classobfuscationdictionary dictionary.txt
-packageobfuscationdictionary dictionary.txt

##Warning
-dontwarn com.android.org.conscrypt.SSLParametersImpl
-dontwarn javax.naming.InvalidNameException
-dontwarn javax.naming.NamingException
-dontwarn javax.naming.directory.Attribute
-dontwarn javax.naming.directory.Attributes
-dontwarn javax.naming.ldap.LdapName
-dontwarn javax.naming.ldap.Rdn
-dontwarn org.apache.harmony.xnet.provider.jsse.SSLParametersImpl
-dontwarn org.ietf.jgss.GSSContext
-dontwarn org.ietf.jgss.GSSCredential
-dontwarn org.ietf.jgss.GSSException
-dontwarn org.ietf.jgss.GSSManager
-dontwarn org.ietf.jgss.GSSName
-dontwarn org.ietf.jgss.Oid
-dontwarn sun.security.x509.X509Key
-dontwarn org.apache.**
-dontwarn org.apache.http.**
-dontwarn org.apache.http.client.protocol.ResponseContentEncoding
-dontwarn org.apache.http.impl.conn.ManagedHttpClientConnectionFactory
-dontwarn javax.annotation.Nullable

##Note
-dontnote android.net.http.*
-dontnote org.apache.commons.codec.**
-dontnote org.apache.http.**

##Keep
-keepnames class com.google.android.gms.** {*;}
-keepattributes *Annotation*
-keepattributes Signature
-keep class net.** { *; }
-keep class org.** { *; }
-keep class android.** { *; }
-keep class org.conscrypt.** { *; }
-keepnames class net.i2p.crypto.eddsa.**
-keep interface org.apache.http.**
-keep public class org.apache.http.**{
public protected *;
}
-keep public class com.trilead.ssh2.** {
public protected *;
}
-keep class go.** { *; }
-keep class libv2ray.** { *; }
-keep class cn.pedant.SweetAlert.Rotate3dAnimation {
    public <init>(...);
 }