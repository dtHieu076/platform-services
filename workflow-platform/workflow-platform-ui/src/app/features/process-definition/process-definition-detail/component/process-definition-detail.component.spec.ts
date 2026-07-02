import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ProcessDefinitionDetailComponent } from './process-definition-detail.component';

describe('ProcessDefinitionDetailComponent', () => {
  let component: ProcessDefinitionDetailComponent;
  let fixture: ComponentFixture<ProcessDefinitionDetailComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ProcessDefinitionDetailComponent]
    }).compileComponents();

    fixture = TestBed.createComponent(ProcessDefinitionDetailComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
