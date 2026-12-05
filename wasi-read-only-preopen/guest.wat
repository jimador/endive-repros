;; Tries every kind of change a guest can make under the preopened directory
;; (fd 3) and prints one line per WASI call with the errno it got.
;;
;; Scratch memory: 0 iovec for stdout, 8 nwritten, 16 iovec for fd_write,
;; 24 opened fd, 28 nwritten, 32 fdstat (24 bytes), 256 strings, 1024 line buffer.
(module
  (import "wasi_snapshot_preview1" "fd_write" (func $fd_write (param i32 i32 i32 i32) (result i32)))
  (import "wasi_snapshot_preview1" "fd_close" (func $fd_close (param i32) (result i32)))
  (import "wasi_snapshot_preview1" "fd_fdstat_get" (func $fd_fdstat_get (param i32 i32) (result i32)))
  (import "wasi_snapshot_preview1" "path_open" (func $path_open (param i32 i32 i32 i32 i32 i64 i64 i32 i32) (result i32)))
  (import "wasi_snapshot_preview1" "path_create_directory" (func $path_create_directory (param i32 i32 i32) (result i32)))
  (import "wasi_snapshot_preview1" "path_rename" (func $path_rename (param i32 i32 i32 i32 i32 i32) (result i32)))
  (import "wasi_snapshot_preview1" "path_unlink_file" (func $path_unlink_file (param i32 i32 i32) (result i32)))
  (import "wasi_snapshot_preview1" "path_remove_directory" (func $path_remove_directory (param i32 i32 i32) (result i32)))

  (memory (export "memory") 1)
  (global $pos (mut i32) (i32.const 1024))

  (data (i32.const 256) "new.txt")
  (data (i32.const 272) "existing.txt")
  (data (i32.const 288) "newdir")
  (data (i32.const 304) "newdir/renamed.txt")
  (data (i32.const 336) "delete-me.txt")
  (data (i32.const 352) "empty-dir")
  (data (i32.const 368) "hello\n")
  (data (i32.const 384) "0123456789abcdef")
  (data (i32.const 416) "fd_fdstat_get(3)")
  (data (i32.const 448) "path_open(new.txt, O_CREAT, FD_WRITE)")
  (data (i32.const 496) "fd_write(new.txt, 6 bytes)")
  (data (i32.const 528) "path_open(existing.txt, O_TRUNC, FD_WRITE)")
  (data (i32.const 576) "path_create_directory(newdir)")
  (data (i32.const 608) "path_rename(new.txt, newdir/renamed.txt)")
  (data (i32.const 656) "path_unlink_file(delete-me.txt)")
  (data (i32.const 688) "path_remove_directory(empty-dir)")
  (data (i32.const 736) " errno=")
  (data (i32.const 752) " rights_base=0x")
  (data (i32.const 768) " rights_inheriting=0x")

  (func $putc (param $c i32)
    (i32.store8 (global.get $pos) (local.get $c))
    (global.set $pos (i32.add (global.get $pos) (i32.const 1))))

  (func $puts (param $p i32) (param $n i32)
    (block $done
      (loop $next
        (br_if $done (i32.eqz (local.get $n)))
        (call $putc (i32.load8_u (local.get $p)))
        (local.set $p (i32.add (local.get $p) (i32.const 1)))
        (local.set $n (i32.sub (local.get $n) (i32.const 1)))
        (br $next))))

  (func $putdec (param $v i32)
    (if (i32.ge_u (local.get $v) (i32.const 10))
      (then (call $putdec (i32.div_u (local.get $v) (i32.const 10)))))
    (call $putc (i32.add (i32.const 48) (i32.rem_u (local.get $v) (i32.const 10)))))

  (func $puthex (param $v i64) (local $shift i32)
    (local.set $shift (i32.const 60))
    (loop $next
      (call $putc
        (i32.load8_u
          (i32.add (i32.const 384)
            (i32.wrap_i64
              (i64.and (i64.shr_u (local.get $v) (i64.extend_i32_u (local.get $shift))) (i64.const 15))))))
      (local.set $shift (i32.sub (local.get $shift) (i32.const 4)))
      (br_if $next (i32.ge_s (local.get $shift) (i32.const 0)))))

  ;; Writes the line buffer and a newline to stdout.
  (func $flush
    (call $putc (i32.const 10))
    (i32.store (i32.const 0) (i32.const 1024))
    (i32.store (i32.const 4) (i32.sub (global.get $pos) (i32.const 1024)))
    (drop (call $fd_write (i32.const 1) (i32.const 0) (i32.const 1) (i32.const 8)))
    (global.set $pos (i32.const 1024)))

  (func $report (param $p i32) (param $n i32) (param $errno i32)
    (call $puts (local.get $p) (local.get $n))
    (call $puts (i32.const 736) (i32.const 7))
    (call $putdec (local.get $errno))
    (call $flush))

  (func (export "_start") (local $errno i32) (local $fd i32)
    ;; The rights the preopen carries.
    (local.set $errno (call $fd_fdstat_get (i32.const 3) (i32.const 32)))
    (call $puts (i32.const 416) (i32.const 16))
    (call $puts (i32.const 736) (i32.const 7))
    (call $putdec (local.get $errno))
    (call $puts (i32.const 752) (i32.const 15))
    (call $puthex (i64.load (i32.const 40)))
    (call $puts (i32.const 768) (i32.const 21))
    (call $puthex (i64.load (i32.const 48)))
    (call $flush)

    ;; Create new.txt (O_CREAT = 1, FD_WRITE = 0x40) and write to it.
    (local.set $errno
      (call $path_open (i32.const 3) (i32.const 0) (i32.const 256) (i32.const 7)
        (i32.const 1) (i64.const 0x40) (i64.const 0) (i32.const 0) (i32.const 24)))
    (call $report (i32.const 448) (i32.const 37) (local.get $errno))
    (if (i32.eqz (local.get $errno))
      (then
        (local.set $fd (i32.load (i32.const 24)))
        (i32.store (i32.const 16) (i32.const 368))
        (i32.store (i32.const 20) (i32.const 6))
        (call $report (i32.const 496) (i32.const 26)
          (call $fd_write (local.get $fd) (i32.const 16) (i32.const 1) (i32.const 28)))
        (drop (call $fd_close (local.get $fd)))))

    ;; Truncate the host-seeded existing.txt (O_TRUNC = 8).
    (local.set $errno
      (call $path_open (i32.const 3) (i32.const 0) (i32.const 272) (i32.const 12)
        (i32.const 8) (i64.const 0x40) (i64.const 0) (i32.const 0) (i32.const 24)))
    (call $report (i32.const 528) (i32.const 42) (local.get $errno))
    (if (i32.eqz (local.get $errno))
      (then (drop (call $fd_close (i32.load (i32.const 24))))))

    (call $report (i32.const 576) (i32.const 29)
      (call $path_create_directory (i32.const 3) (i32.const 288) (i32.const 6)))
    (call $report (i32.const 608) (i32.const 40)
      (call $path_rename (i32.const 3) (i32.const 256) (i32.const 7) (i32.const 3) (i32.const 304) (i32.const 18)))
    (call $report (i32.const 656) (i32.const 31)
      (call $path_unlink_file (i32.const 3) (i32.const 336) (i32.const 13)))
    (call $report (i32.const 688) (i32.const 32)
      (call $path_remove_directory (i32.const 3) (i32.const 352) (i32.const 9))))
)
