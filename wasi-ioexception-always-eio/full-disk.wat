;; Opens out.bin in the first preopen (fd 3) and writes 64 KiB to it up to
;; 64 times. Exits with the first nonzero fd_write errno, 0 if every write
;; succeeds, or 100 + errno if path_open fails.
(module
  (import "wasi_snapshot_preview1" "path_open"
    (func $path_open (param i32 i32 i32 i32 i32 i64 i64 i32 i32) (result i32)))
  (import "wasi_snapshot_preview1" "fd_write"
    (func $fd_write (param i32 i32 i32 i32) (result i32)))
  (import "wasi_snapshot_preview1" "proc_exit"
    (func $proc_exit (param i32)))

  (memory (export "memory") 2)

  ;; 0: the path. 16: one iovec, base 65536, length 65536.
  ;; 24: nwritten. 32: the opened fd. The buffer is the second page.
  (data (i32.const 0) "out.bin")
  (data (i32.const 16) "\00\00\01\00\00\00\01\00")

  (func (export "_start")
    (local $errno i32)
    (local $i i32)
    ;; oflags O_CREAT|O_TRUNC = 9, rights fd_write = 1 << 6
    (local.set $errno
      (call $path_open
        (i32.const 3) (i32.const 0) (i32.const 0) (i32.const 7)
        (i32.const 9) (i64.const 64) (i64.const 0) (i32.const 0)
        (i32.const 32)))
    (if (local.get $errno)
      (then (call $proc_exit (i32.add (i32.const 100) (local.get $errno)))))
    (loop $write
      (local.set $errno
        (call $fd_write
          (i32.load (i32.const 32)) (i32.const 16) (i32.const 1) (i32.const 24)))
      (if (local.get $errno)
        (then (call $proc_exit (local.get $errno))))
      (local.set $i (i32.add (local.get $i) (i32.const 1)))
      (br_if $write (i32.lt_u (local.get $i) (i32.const 64))))
    (call $proc_exit (i32.const 0))))
