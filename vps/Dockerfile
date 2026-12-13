# Backend Kyora (Deno) — kode yang sama persis dengan Supabase Edge Function.
FROM denoland/deno:2.1.4
WORKDIR /app
COPY supabase/functions/kyora/ ./
RUN deno cache index.ts
USER deno
EXPOSE 8787
CMD ["deno", "run", "--allow-net", "--allow-env", "index.ts"]
