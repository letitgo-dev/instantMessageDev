package org.todo.im.server;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.MessageToMessageDecoder;
import io.netty.handler.codec.MessageToMessageEncoder;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.todo.im.handler.IMHandler;

import java.net.InetSocketAddress;
import java.util.List;

@Component
public class IMServer {

    @Value("${server.netty.port:8080}")
    private int port;

    @Value("${server.netty.url:0.0.0.0}")
    private String url;

    @Autowired
    private IMHandler imHandler;

    public void start() throws Exception {
        EventLoopGroup bossGroup = new NioEventLoopGroup(1);
        EventLoopGroup workerGroup = new NioEventLoopGroup();

        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ch.pipeline().addLast(new HttpServerCodec());
                            ch.pipeline().addLast(new HttpObjectAggregator(65536));
                            ch.pipeline().addLast(new WebSocketServerProtocolHandler("/ws", null, true));
                            ch.pipeline().addLast(new MessageToMessageDecoder<TextWebSocketFrame>() {
                                @Override
                                protected void decode(io.netty.channel.ChannelHandlerContext ctx,
                                                      TextWebSocketFrame frame,
                                                      List<Object> out) {
                                    out.add(frame.text());
                                }
                            });
                            ch.pipeline().addLast(new MessageToMessageEncoder<String>() {
                                @Override
                                protected void encode(io.netty.channel.ChannelHandlerContext ctx,
                                                      String msg,
                                                      List<Object> out) {
                                    out.add(new TextWebSocketFrame(msg));
                                }
                            });
                            ch.pipeline().addLast(imHandler);
                        }
                    })
                    .option(ChannelOption.SO_BACKLOG, 128)
                    .childOption(ChannelOption.SO_KEEPALIVE, true);

            InetSocketAddress address = new InetSocketAddress(
                    url,
                    port
            );
            ChannelFuture future = bootstrap.bind(address).sync();
            System.out.println("IM Server started on port " + port);
            future.channel().closeFuture().sync();
        } finally {
            workerGroup.shutdownGracefully();
            bossGroup.shutdownGracefully();
        }
    }
}

