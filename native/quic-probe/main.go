package main
import("context";"crypto/tls";"crypto/x509";"fmt";"io";"net/http";"os";"path/filepath";"time";"github.com/quic-go/quic-go";"github.com/quic-go/quic-go/http3")
func main(){
 if len(os.Args)!=2 {os.Exit(2)}
 url:=os.Args[1];if url!="https://www.google.com/generate_204"&&url!="https://cloudflare-quic.com/"{os.Exit(2)}
 roots:=x509.NewCertPool()
 for _,dir:=range []string{"/apex/com.android.conscrypt/cacerts","/system/etc/security/cacerts"}{files,_:=os.ReadDir(dir);for _,file:=range files{if b,e:=os.ReadFile(filepath.Join(dir,file.Name()));e==nil{roots.AppendCertsFromPEM(b)}}}
 transport:=&http3.Transport{TLSClientConfig:&tls.Config{RootCAs:roots,MinVersion:tls.VersionTLS13},QUICConfig:&quic.Config{HandshakeIdleTimeout:3*time.Second,MaxIdleTimeout:5*time.Second}}
 defer transport.Close()
 ctx,cancel:=context.WithTimeout(context.Background(),6*time.Second);defer cancel()
 request,e:=http.NewRequestWithContext(ctx,"GET",url,nil);if e!=nil{os.Exit(2)};request.Header.Set("Range","bytes=0-1023")
 response,e:=(&http.Client{Transport:transport,CheckRedirect:func(*http.Request,[]*http.Request)error{return http.ErrUseLastResponse}}).Do(request)
 if e!=nil{fmt.Println("QUIC unavailable");os.Exit(1)}
 defer response.Body.Close();io.CopyN(io.Discard,response.Body,1024)
 if response.ProtoMajor!=3||response.StatusCode<200||response.StatusCode>=400{fmt.Printf("HTTP/3 %d\n",response.StatusCode);os.Exit(1)}
 fmt.Printf("HTTP/3 %d\n",response.StatusCode)
}
