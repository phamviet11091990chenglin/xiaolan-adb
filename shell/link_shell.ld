ENTRY(_start)
SECTIONS {
  . = 0;
  .image : { *(.image) }
  /DISCARD/ : { *(.comment) *(.note*) *(.eh_frame*) *(.ARM*) }
}
