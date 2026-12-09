use tg_ws_proxy_rs::{check, config::Config, server};

#[tokio::main]
async fn main() {
    let mut config = Config::from_args();
    if config.print_links {
        match server::connection_links(&config) {
            Ok(links) => links.iter().for_each(|link| println!("{link}")),
            Err(_) => std::process::exit(1),
        }
        return;
    }
    if !config.check_listener {
        if server::run(config, std::future::pending()).await.is_err() {
            std::process::exit(1);
        }
        return;
    }

    // Test the served route once, rather than testing every fallback domain
    // before sending the MTProto request through our own listener.
    let mut probe = config.clone();
    probe.cf_domains.clear();
    probe.cf_worker_domains.clear();
    probe.mtproto_proxies.clear();
    probe.default_domains = false;
    config.check = false;
    config.check_listener = false;
    let outbound = match probe.outbound_connector() {
        Ok(value) => value,
        Err(_) => std::process::exit(1),
    };
    let (stop_tx, stop_rx) = tokio::sync::oneshot::channel();
    let (verdict_tx, verdict_rx) = tokio::sync::oneshot::channel();
    let serving = server::run_with_listen(
        config,
        async { let _ = stop_rx.await; },
        move |listener| {
            tokio::spawn(async move {
                let okay = check::run_check_with_outbound(&probe, &outbound, Some(listener.addr)).await;
                let _ = verdict_tx.send(okay);
                let _ = stop_tx.send(());
            });
        },
    ).await;
    if serving.is_err() || !verdict_rx.await.unwrap_or(false) {
        std::process::exit(1);
    }
}
